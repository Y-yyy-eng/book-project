package edu.campus.menu.book.service;

import edu.campus.menu.book.DTO.CreateOrderRequest;
import edu.campus.menu.book.Exception.BusinssException;
import edu.campus.menu.book.common.Errorcode;
import edu.campus.menu.book.common.PageResult;
import edu.campus.menu.book.common.bookConstants;
import edu.campus.menu.book.entity.Book;
import edu.campus.menu.book.entity.CartItem;
import edu.campus.menu.book.entity.Order;
import edu.campus.menu.book.entity.OrderItem;
import edu.campus.menu.book.entity.OrderQuery;
import edu.campus.menu.book.mapper.BookMapper;
import edu.campus.menu.book.mapper.CartMapper;
import edu.campus.menu.book.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService
{
    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final OrderMapper orderMapper;
    private final BookMapper bookMapper;
    private final CartMapper cartMapper;
    private final StockCacheService stockCache;
    private final StringRedisTemplate redis;

    // ==================== 管理端 ====================

    public PageResult<Order> page(OrderQuery query)
    {
        OrderQuery q = query == null ? new OrderQuery() : query;
        long total = orderMapper.countPage(q);
        if (total == 0)
        {
            return PageResult.of(0, q.page(), q.size(), Collections.emptyList());
        }
        return PageResult.of(total, q.page(), q.size(), orderMapper.selectPage(q, q.offset(), q.size()));
    }

    //获取订单明细信息
    public Order detail(Long id)
    {
        Order order = orderMapper.selectById(id);
        if (order == null)
        {
            throw new BusinssException(Errorcode.ORDER_NOT_FOUND);
        }
        order.setItems(orderMapper.selectItems(id));
        return order;
    }

    @Transactional
    public Order pay(Long id)
    {
        Order order = transit(id, bookConstants.OrderRule.STATUS_PENDING, bookConstants.OrderRule.STATUS_PAID);
        //支付成功就不该再被超时任务取消
        deleteExpireKey(id);
        return order;
    }

    @Transactional
    public Order ship(Long id)
    {
        return transit(id, bookConstants.OrderRule.STATUS_PAID, bookConstants.OrderRule.STATUS_SHIPPED);
    }

    @Transactional
    public Order complete(Long id)
    {
        return transit(id, bookConstants.OrderRule.STATUS_SHIPPED, bookConstants.OrderRule.STATUS_DONE);
    }

    @Transactional
    public Order cancel(Long id)
    {
        if (orderMapper.selectById(id) == null)
        {
            throw new BusinssException(Errorcode.ORDER_NOT_FOUND);
        }
        if (orderMapper.cancel(id) == 0)
        {
            throw new BusinssException(Errorcode.ORDER_STATUS_INVALID);
        }
        restoreStock(id);
        deleteExpireKey(id);
        return detail(id);
    }

    // ==================== 用户端 ====================

    /**
     * 创建订单。
     * Redis 预扣 + DB CAS 扣减双层防超卖；Redis 不参与事务，失败时手动补偿。
     */
    @Transactional
    public Order create(Integer userId, String username, CreateOrderRequest req)
    {
        //1. 汇总要购买的商品（相同 bookId 合并，单件封顶 99）
        LinkedHashMap<Long, Integer> wanted = new LinkedHashMap<>();
        if (req.getItems() != null && !req.getItems().isEmpty())
        {
            for (CreateOrderRequest.Item it : req.getItems())
            {
                if (it == null || it.getId() == null || it.getQty() == null || it.getQty() < 1)
                {
                    continue;
                }
                int qty = Math.min(it.getQty(), bookConstants.Cart.MAX_QTY);
                wanted.merge(it.getId(), qty, (a, b) -> Math.min(a + b, bookConstants.Cart.MAX_QTY));
            }
        }
        else
        {
            //未指定商品则直接结算整个购物车
            for (CartItem row : cartMapper.selectByUser(userId))
            {
                if (row.getBookId() != null && row.getQty() != null && row.getQty() > 0)
                {
                    wanted.put(row.getBookId(), Math.min(row.getQty(), bookConstants.Cart.MAX_QTY));
                }
            }
        }
        if (wanted.isEmpty())
        {
            throw new BusinssException(Errorcode.PARAM_INVALID);
        }

        //2. 商品校验：存在 + 上架 + 库存充足
        Map<Long, Book> index = new HashMap<>();
        for (Book b : bookMapper.selectByIds(wanted.keySet()))
        {
            index.put(b.getId(), b);
        }
        for (Map.Entry<Long, Integer> e : wanted.entrySet())
        {
            Book b = index.get(e.getKey());
            if (b == null)
            {
                throw new BusinssException(Errorcode.BOOK_NOT_FOUND);
            }
            if (b.getStatus() == null || b.getStatus() != 1)
            {
                throw new BusinssException(Errorcode.BOOK_OFF_SHELF);
            }
            if (b.getStock() == null || b.getStock() < e.getValue())
            {
                throw new BusinssException(Errorcode.STOCK_NOT_ENOUGH);
            }
        }

        //已成功预扣的商品，用于失败补偿
        LinkedHashMap<Long, Integer> deducted = new LinkedHashMap<>();
        try
        {
            //3. Redis 预扣（第一道闸门）
            for (Map.Entry<Long, Integer> e : wanted.entrySet())
            {
                if (!stockCache.tryDeduct(e.getKey(), e.getValue()))
                {
                    throw new BusinssException(Errorcode.STOCK_NOT_ENOUGH);
                }
                deducted.put(e.getKey(), e.getValue());
            }

            //4. DB 扣减（最终裁决，返回 0 说明被并发抢光）
            for (Map.Entry<Long, Integer> e : wanted.entrySet())
            {
                if (bookMapper.deductStock(e.getKey(), e.getValue()) == 0)
                {
                    throw new BusinssException(Errorcode.STOCK_NOT_ENOUGH);
                }
            }

            //5. 写订单
            Order order = new Order();
            order.setOrderNo(nextOrderNo());
            order.setUserId(userId);
            order.setUsername(username);
            order.setStatus(bookConstants.OrderRule.STATUS_PENDING);
            order.setReceiverName(req.getReceiverName().trim());
            order.setReceiverPhone(req.getReceiverPhone().trim());
            order.setReceiverAddress(req.getReceiverAddress().trim());
            order.setExpireTime(LocalDateTime.now().plusMinutes(bookConstants.OrderRule.PAY_TIMEOUT_MINUTES));

            List<OrderItem> items = new ArrayList<>();
            BigDecimal total = BigDecimal.ZERO;
            int count = 0;
            for (Map.Entry<Long, Integer> e : wanted.entrySet())
            {
                Book b = index.get(e.getKey());
                OrderItem oi = new OrderItem();
                oi.setBookId(b.getId());
                oi.setTitle(b.getTitle());
                oi.setPrice(b.getPrice());
                oi.setQty(e.getValue());
                oi.setSubtotal(b.getPrice().multiply(BigDecimal.valueOf(e.getValue())));
                items.add(oi);
                total = total.add(oi.getSubtotal());
                count += e.getValue();
            }
            order.setTotalAmount(total);
            order.setPayAmount(total);
            order.setItemCount(count);
            orderMapper.insertOrder(order);
            orderMapper.insertItems(order.getId(), items);

            //6. 清掉购物车里已下单的商品
            for (Long bookId : wanted.keySet())
            {
                cartMapper.deleteOne(userId, bookId);
            }

            //7. 打过期标记，30 分钟后自动取消
            writeExpireKey(order.getId());

            return detail(order.getId());
        }
        catch (RuntimeException ex)
        {
            //Redis 不随数据库事务回滚，必须手动把预扣的库存还回去
            deducted.forEach(stockCache::rollback);
            throw ex;
        }
        finally
        {
            deleteCartCache(userId);
        }
    }

    public PageResult<Order> pageForUser(Integer userId, OrderQuery query)
    {
        OrderQuery q = query == null ? new OrderQuery() : query;
        long total = orderMapper.countByUser(userId, q);
        if (total == 0)
        {
            return PageResult.of(0, q.page(), q.size(), Collections.emptyList());
        }
        return PageResult.of(total, q.page(), q.size(), orderMapper.selectByUser(userId, q, q.offset(), q.size()));
    }

    public Order detailForUser(Integer userId, Long id)
    {
        Order order = orderMapper.selectById(id);
        //不属于自己时统一返回"订单不存在"，避免通过错误码枚举他人订单号
        if (order == null || !Objects.equals(order.getUserId(), userId))
        {
            throw new BusinssException(Errorcode.ORDER_NOT_FOUND);
        }
        order.setItems(orderMapper.selectItems(id));
        return order;
    }

    @Transactional
    public Order cancelByUser(Integer userId, Long id)
    {
        Order order = detailForUser(userId, id);
        if (!bookConstants.OrderRule.STATUS_PENDING.equals(order.getStatus()))
        {
            throw new BusinssException(Errorcode.ORDER_STATUS_INVALID);
        }
        if (orderMapper.cancelPending(id) == 0)
        {
            throw new BusinssException(Errorcode.ORDER_STATUS_INVALID);
        }
        restoreStock(id);
        deleteExpireKey(id);
        return detail(id);
    }

    // ==================== 超时取消 ====================

    public List<Long> findExpiredOrderIds(int limit)
    {
        int size = Math.min(Math.max(limit, 1), 500);
        return orderMapper.selectExpiredIds(size);
    }

    /**
     * 幂等取消：Redis 监听和定时任务都会调这里，
     * CAS 更新保证同一笔订单只会被成功取消一次，库存不会被重复回补。
     */
    @Transactional
    public boolean cancelExpired(Long orderId)
    {
        Order order = orderMapper.selectById(orderId);
        if (order == null || !bookConstants.OrderRule.STATUS_PENDING.equals(order.getStatus()))
        {
            return false;
        }
        if (orderMapper.cancelPending(orderId) == 0)
        {
            return false;
        }
        restoreStock(orderId);
        deleteExpireKey(orderId);
        log.info("[订单超时取消] orderNo={}", order.getOrderNo());
        return true;
    }

    // ==================== 内部方法 ====================

    /**
     * to --目标状态
     * from --期望的当前状态
     * */
    private Order transit(Long id, String from, String to)
    {
        if (orderMapper.selectById(id) == null)
        {
            throw new BusinssException(Errorcode.ORDER_NOT_FOUND);
        }
        if (orderMapper.transition(id, from, to) == 0)
        {
            throw new BusinssException(Errorcode.ORDER_STATUS_INVALID);
        }
        return detail(id);
    }

    private void restoreStock(Long orderId)
    {
        for (OrderItem it : orderMapper.selectItems(orderId))
        {
            if (it.getBookId() == null || it.getQty() == null)
            {
                continue;
            }
            bookMapper.restoreStock(it.getBookId(), it.getQty());
            stockCache.restore(it.getBookId(), it.getQty());
        }
    }

    private String nextOrderNo()
    {
        return LocalDateTime.now().format(NO_FMT) + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }

    private void writeExpireKey(Long orderId)
    {
        try
        {
            redis.opsForValue().set(bookConstants.OrderRule.expireKey(orderId), "1",
                    Duration.ofMinutes(bookConstants.OrderRule.PAY_TIMEOUT_MINUTES));
        }
        catch (Exception e)
        {
            //写失败不影响下单，定时任务照样能按 expire_time 兜底
            log.warn("[订单] 写入过期标记失败 orderId={}", orderId, e);
        }
    }

    private void deleteExpireKey(Long orderId)
    {
        try
        {
            redis.delete(bookConstants.OrderRule.expireKey(orderId));
        }
        catch (Exception e)
        {
            log.warn("[订单] 删除过期标记失败 orderId={}", orderId, e);
        }
    }

    private void deleteCartCache(Integer userId)
    {
        try
        {
            redis.delete(bookConstants.Cart.userKey(userId));
        }
        catch (Exception e)
        {
            log.warn("[订单] 清理购物车缓存失败 userId={}", userId, e);
        }
    }
}