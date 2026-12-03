package edu.campus.menu.book.service;

import edu.campus.menu.book.common.bookConstants;
import edu.campus.menu.book.entity.Book;
import edu.campus.menu.book.mapper.BookMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.util.Collections;

/**
 * 库存预扣：Redis 侧的高并发闸门。
 *
 * key = stock:book:{bookId}，value = 剩余库存
 *
 * 扣减用 Lua 保证「判断 + 扣减」原子，避免 GET 完再 DECRBY 之间的竞态。
 * 返回值约定：-1 = 缓存未装载；0 = 库存不足；1 = 扣减成功
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StockCacheService
{
    private static final RedisScript<Long> DEDUCT = new DefaultRedisScript<>(
            "local cur = redis.call('GET', KEYS[1]) " +
                    "if not cur then return -1 end " +
                    "local qty = tonumber(ARGV[1]) " +
                    "if tonumber(cur) < qty then return 0 end " +
                    "redis.call('DECRBY', KEYS[1], qty) " +
                    "return 1", Long.class);

    /**
     * 回滚/回补：只在 key 存在时 INCRBY。
     * 如果 key 不存在说明缓存已被清空，下次会从 DB 重新装载，不需要在这里补。
     */
    private static final RedisScript<Long> GIVE_BACK = new DefaultRedisScript<>(
            "if redis.call('EXISTS', KEYS[1]) == 1 then " +
                    "return redis.call('INCRBY', KEYS[1], ARGV[1]) end " +
                    "return 0", Long.class);

    private final StringRedisTemplate redis;
    private final BookMapper bookMapper;

    /**
     * 尝试预扣库存。
     * Redis 不可用时返回 true（降级为只靠数据库扣减），保证下单不被缓存故障阻断。
     */
    public boolean tryDeduct(Long bookId, int qty)
    {
        String key = bookConstants.OrderRule.stockKey(bookId);
        try
        {
            Long r = exec(DEDUCT, key, qty);
            if (r != null && r == -1L)
            {
                loadFromDb(bookId);
                r = exec(DEDUCT, key, qty);
            }
            if (r == null)
            {
                return true;
            }
            if (r == -1L)
            {
                return false;
            }
            return r == 1L;
        }
        catch (Exception e)
        {
            log.warn("[库存预扣] Redis 不可用，降级为仅数据库扣减 bookId={}", bookId, e);
            return true;
        }
    }

    /** 下单失败时把刚才预扣的库存还回去 */
    public void rollback(Long bookId, int qty)
    {
        try
        {
            exec(GIVE_BACK, bookConstants.OrderRule.stockKey(bookId), qty);
        }
        catch (Exception e)
        {
            log.warn("[库存预扣] 回滚失败 bookId={}, qty={}", bookId, qty, e);
        }
    }

    /** 取消订单时回补库存 */
    public void restore(Long bookId, int qty)
    {
        rollback(bookId, qty);
    }

    /** 管理员改库存 / 删图书时清掉缓存，下次下单从 DB 重新装载 */
    public void evict(Long bookId)
    {
        try
        {
            redis.delete(bookConstants.OrderRule.stockKey(bookId));
        }
        catch (Exception e)
        {
            log.warn("[库存预扣] 清除库存缓存失败 bookId={}", bookId, e);
        }
    }

    private Long exec(RedisScript<Long> script, String key, int qty)
    {
        return redis.execute(script, Collections.singletonList(key), String.valueOf(qty));
    }

    /**
     * setIfAbsent 而不是 set：并发首次装载时不会把别人刚扣过的值覆盖回去
     */
    private void loadFromDb(Long bookId)
    {
        Book book = bookMapper.selectById(bookId);
        if (book == null || book.getStock() == null)
        {
            return;
        }
        redis.opsForValue().setIfAbsent(bookConstants.OrderRule.stockKey(bookId), String.valueOf(book.getStock()));
    }
}