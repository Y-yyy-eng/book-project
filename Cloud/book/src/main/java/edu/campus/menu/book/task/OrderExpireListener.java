package edu.campus.menu.book.task;

import edu.campus.menu.book.common.bookConstants;
import edu.campus.menu.book.service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.listener.KeyExpirationEventMessageListener;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * 监听 Redis key 过期事件，处理 order:expire:{orderId}。
 *
 * 注意：过期事件是「惰性 + 不可靠」的（key 无人访问可能不触发、主从切换会丢事件），
 * 所以这里只当加速器，真正的兜底是 OrderExpireScheduler。
 */
@Slf4j
@Component
public class OrderExpireListener extends KeyExpirationEventMessageListener
{
    private final OrderService orderService;

    public OrderExpireListener(RedisMessageListenerContainer listenerContainer, OrderService orderService)
    {
        super(listenerContainer);
        this.orderService = orderService;
        //启动时尝试自动开启 keyspace 通知（Redis 禁用 CONFIG 命令时会失败，不影响定时兜底）
        setKeyspaceNotificationsConfigParameter("Ex");
    }

    @Override
    protected void doHandleMessage(Message message)
    {
        String key = new String(message.getBody(), StandardCharsets.UTF_8);
        if (!key.startsWith(bookConstants.OrderRule.EXPIRE_PREFIX))
        {
            return;
        }
        String idText = key.substring(bookConstants.OrderRule.EXPIRE_PREFIX.length());
        try
        {
            Long orderId = Long.valueOf(idText);
            if (orderService.cancelExpired(orderId))
            {
                log.info("[订单过期监听] 已自动取消 orderId={}", orderId);
            }
        }
        catch (Exception e)
        {
            log.warn("[订单过期监听] 处理失败 key={}", key, e);
        }
    }
}