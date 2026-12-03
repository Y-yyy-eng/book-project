package edu.campus.menu.book.task;

import edu.campus.menu.book.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 过期订单兜底扫描。
 * 即使 Redis 没开 keyspace 通知、事件丢了，也能靠 DB 的 expire_time 兜住。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderExpireScheduler
{
    private static final int BATCH = 50;

    private final OrderService orderService;

    //启动 60s 后开始，之后每 60s 扫一次
    @Scheduled(initialDelay = 60_000L, fixedDelay = 60_000L)
    public void cancelExpiredOrders()
    {
        List<Long> ids;
        try
        {
            ids = orderService.findExpiredOrderIds(BATCH);
        }
        catch (Exception e)
        {
            log.warn("[订单超时扫描] 查询失败", e);
            return;
        }
        if (ids == null || ids.isEmpty())
        {
            return;
        }
        int cancelled = 0;
        for (Long id : ids)
        {
            try
            {
                if (orderService.cancelExpired(id))
                {
                    cancelled++;
                }
            }
            catch (Exception e)
            {
                //单笔失败不影响整批
                log.warn("[订单超时扫描] 取消失败 orderId={}", id, e);
            }
        }
        if (cancelled > 0)
        {
            log.info("[订单超时扫描] 本轮自动取消 {} 笔订单", cancelled);
        }
    }
}