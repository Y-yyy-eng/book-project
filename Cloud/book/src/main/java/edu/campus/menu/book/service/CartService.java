package edu.campus.menu.book.service;

import edu.campus.menu.book.Exception.BusinssException;
import edu.campus.menu.book.common.Errorcode;
import edu.campus.menu.book.common.bookConstants;
import edu.campus.menu.book.entity.Book;
import edu.campus.menu.book.entity.Cart;
import edu.campus.menu.book.entity.CartItem;
import edu.campus.menu.book.DTO.CartItemRequest;
import edu.campus.menu.book.mapper.BookMapper;
import edu.campus.menu.book.mapper.CartMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartService
{
    private final CartMapper cartMapper;
    private final BookMapper bookMapper;
    private final StringRedisTemplate redis;

    /**
     * 购物车以 MySQL 为准，Redis Hash 做缓存：
     * key  = cart:user:{userId}
     * field= bookId，value = qty
     * */
    public Cart view(Integer userId)
    {
        String key = bookConstants.Cart.userKey(userId);
        try
        {
            if (Boolean.TRUE.equals(redis.hasKey(key)))
            {
                return assemble(readQty(key));
            }
        }
        catch (Exception e)
        {
            //Redis 不可用时降级为直接查库，不影响下单主流程
            log.warn("购物车缓存读取失败，降级查库 userId={}", userId, e);
        }
        Map<Long, Integer> fromDb = loadFromDb(userId);
        backfill(key, fromDb);
        return assemble(fromDb);
    }

    public int count(Integer userId)
    {
        return cartMapper.countItems(userId);
    }

    @Transactional
    public Cart addItem(Integer userId, Long bookId, int qty)
    {
        Book book = requireOnSale(bookId);
        if (qty < 1 || qty > bookConstants.Cart.MAX_QTY)
        {
            throw new BusinssException(Errorcode.PARAM_INVALID);
        }
        int cap = Math.min(book.getStock() == null ? 0 : book.getStock(), bookConstants.Cart.MAX_QTY);
        if (cap < 1)
        {
            throw new BusinssException(Errorcode.STOCK_NOT_ENOUGH);
        }
        cartMapper.addQty(userId, bookId, qty, cap);
        touch(userId, bookId, cartMapper.selectQty(userId, bookId));
        return view(userId);
    }

    @Transactional
    public Cart updateQty(Integer userId, Long bookId, int qty)
    {
        Book book = requireOnSale(bookId);
        if (qty < 1 || qty > bookConstants.Cart.MAX_QTY)
        {
            throw new BusinssException(Errorcode.PARAM_INVALID);
        }
        if (cartMapper.selectQty(userId, bookId) == null)
        {
            throw new BusinssException(Errorcode.CART_ITEM_NOT_FOUND);
        }
        if (book.getStock() == null || book.getStock() < qty)
        {
            throw new BusinssException(Errorcode.STOCK_NOT_ENOUGH);
        }
        cartMapper.setQty(userId, bookId, qty);
        touch(userId, bookId, qty);
        return view(userId);
    }

    @Transactional
    public Cart removeItem(Integer userId, Long bookId)
    {
        if (cartMapper.deleteOne(userId, bookId) == 0)
        {
            throw new BusinssException(Errorcode.CART_ITEM_NOT_FOUND);
        }
        touch(userId, bookId, null);
        return view(userId);
    }

    @Transactional
    public void clear(Integer userId)
    {
        cartMapper.deleteAll(userId);
        deleteCache(userId);
    }

    /**
     * 登录后把前端 localStorage 里的游客购物车合并进来
     * 已存在的商品做数量累加，同样封顶库存
     * */
    @Transactional
    public Cart merge(Integer userId, List<CartItemRequest> items)
    {
        if (items == null || items.isEmpty())
        {
            return view(userId);
        }
        Map<Long, Integer> wanted = new LinkedHashMap<>();
        for (CartItemRequest r : items)
        {
            if (r == null || r.getBookId() == null || r.getQty() == null || r.getQty() < 1)
            {
                continue;
            }
            int q = Math.min(r.getQty(), bookConstants.Cart.MAX_QTY);
            wanted.merge(r.getBookId(), q, (a, b) -> Math.min(a + b, bookConstants.Cart.MAX_QTY));
        }
        if (wanted.isEmpty())
        {
            return view(userId);
        }
        Map<Long, Book> index = new HashMap<>();
        for (Book b : bookMapper.selectByIds(wanted.keySet()))
        {
            index.put(b.getId(), b);
        }
        for (Map.Entry<Long, Integer> e : wanted.entrySet())
        {
            Book b = index.get(e.getKey());
            //已删除或已下架的书直接跳过，不污染购物车
            if (b == null || b.getStatus() == null || b.getStatus() != 1)
            {
                continue;
            }
            int cap = Math.min(b.getStock() == null ? 0 : b.getStock(), bookConstants.Cart.MAX_QTY);
            if (cap < 1)
            {
                continue;
            }
            cartMapper.addQty(userId, e.getKey(), e.getValue(), cap);
        }
        //直接删缓存，让下次读从库里重建，避免逐条拼装缓存
        deleteCache(userId);
        return view(userId);
    }

    private Book requireOnSale(Long bookId)
    {
        Book book = bookId == null ? null : bookMapper.selectById(bookId);
        if (book == null)
        {
            throw new BusinssException(Errorcode.BOOK_NOT_FOUND);
        }
        if (book.getStatus() == null || book.getStatus() != 1)
        {
            throw new BusinssException(Errorcode.BOOK_OFF_SHELF);
        }
        return book;
    }

    private Map<Long, Integer> loadFromDb(Integer userId)
    {
        Map<Long, Integer> qty = new LinkedHashMap<>();
        for (CartItem row : cartMapper.selectByUser(userId))
        {
            qty.put(row.getBookId(), row.getQty());
        }
        return qty;
    }

    private Map<Long, Integer> readQty(String key)
    {
        Map<Long, Integer> qty = new LinkedHashMap<>();
        Map<Object, Object> raw = redis.opsForHash().entries(key);
        for (Map.Entry<Object, Object> e : raw.entrySet())
        {
            String field = String.valueOf(e.getKey());
            if (bookConstants.Cart.META_FIELD.equals(field))
            {
                continue;
            }
            try
            {
                qty.put(Long.valueOf(field), Integer.valueOf(String.valueOf(e.getValue())));
            }
            catch (NumberFormatException ignore)
            {
                //忽略脏数据，下次回源会自动修正
            }
        }
        return qty;
    }

    private Cart assemble(Map<Long, Integer> qtyMap)
    {
        Cart cart = new Cart();
        if (qtyMap == null || qtyMap.isEmpty())
        {
            return cart;
        }
        Map<Long, Book> index = new HashMap<>();
        for (Book b : bookMapper.selectByIds(qtyMap.keySet()))
        {
            index.put(b.getId(), b);
        }
        List<CartItem> items = new ArrayList<>();
        for (Map.Entry<Long, Integer> e : qtyMap.entrySet())
        {
            Book b = index.get(e.getKey());
            if (b == null)
            {
                continue;
            }
            int qty = e.getValue();
            CartItem it = new CartItem();
            it.setBookId(b.getId());
            it.setTitle(b.getTitle());
            it.setAuthor(b.getAuthor());
            it.setCover(b.getCover());
            it.setPrice(b.getPrice());
            it.setStock(b.getStock());
            it.setStatus(b.getStatus());
            it.setQty(qty);
            it.setSubtotal(b.getPrice().multiply(BigDecimal.valueOf(qty)));
            it.setAvailable(b.getStatus() != null && b.getStatus() == 1
                    && b.getStock() != null && b.getStock() >= qty);
            items.add(it);
        }
        items.sort(Comparator.comparing(CartItem::getBookId).reversed());
        cart.setItems(items);
        cart.setTotalQty(items.stream().mapToInt(CartItem::getQty).sum());
        cart.setTotalAmount(items.stream().map(CartItem::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add));
        return cart;
    }

    /**
     * 回填缓存。放进 META_FIELD 让空购物车也留下一个 key，
     * 否则"购物车为空"每次都会穿透到数据库
     * */
    private void backfill(String key, Map<Long, Integer> qty)
    {
        try
        {
            Map<String, String> hash = new HashMap<>();
            qty.forEach((bookId, q) -> hash.put(String.valueOf(bookId), String.valueOf(q)));
            hash.put(bookConstants.Cart.META_FIELD, "1");
            redis.opsForHash().putAll(key, hash);
            redis.expire(key, bookConstants.Cart.TTL);
        }
        catch (Exception e)
        {
            log.warn("购物车缓存回填失败 key={}", key, e);
        }
    }

    /**
     * 单条写穿透：qty 为 null 表示该商品被移除
     * 缓存更新失败就删掉整个 key，保证不会读到比数据库更新的脏值
     * */
    private void touch(Integer userId, Long bookId, Integer qty)
    {
        String key = bookConstants.Cart.userKey(userId);
        try
        {
            //缓存不存在时不写单条，否则会造出"只有这一本书"的残缺缓存，交给 view() 从库里全量回填
            if (!Boolean.TRUE.equals(redis.hasKey(key)))
            {
                return;
            }
            String field = String.valueOf(bookId);
            if (qty == null)
            {
                redis.opsForHash().delete(key, field);
            }
            else
            {
                redis.opsForHash().put(key, field, String.valueOf(qty));
            }
            redis.opsForHash().put(key, bookConstants.Cart.META_FIELD, "1");
            redis.expire(key, bookConstants.Cart.TTL);
        }
        catch (Exception e)
        {
            log.warn("购物车缓存更新失败，降级删缓存 userId={}", userId, e);
            deleteCache(userId);
        }
    }

    private void deleteCache(Integer userId)
    {
        try
        {
            redis.delete(bookConstants.Cart.userKey(userId));
        }
        catch (Exception e)
        {
            log.warn("购物车缓存删除失败 userId={}", userId, e);
        }
    }
}