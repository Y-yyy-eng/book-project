package edu.campus.menu.auth.common;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

/**
 * 滑动窗口限流器
 * 指定时间窗口内限制某个 key 的请求次数
 * */


@Component
@RequiredArgsConstructor
public class RedisRateLimiter
{
    //用于实现redis原子性
    private static final DefaultRedisScript<Long> SCRIPT = new DefaultRedisScript<>();

    static
    {
        //lua脚本返回类型
        SCRIPT.setResultType(Long.class);
        //脚本内容
        SCRIPT.setScriptText("""
                local key = KEYS[1]
                local now = tonumber(ARGV[1])
                local window = tonumber(ARGV[2])
                local limit = tonumber(ARGV[3])
                local member = ARGV[4]

                redis.call('ZREMRANGEBYSCORE', key, 0, now - window)
                if tonumber(redis.call('ZCARD', key)) >= limit then
                    return 0
                end

                redis.call('ZADD', key, now, member)
                redis.call('PEXPIRE', key, window)
                return 1
                """);
    }

    private final StringRedisTemplate redis;

    public boolean tryAcquire(String key, int limit, Duration window)
    {
        Long allowed = redis.execute(
                SCRIPT,
                List.of(key),
                String.valueOf(System.currentTimeMillis()),
                String.valueOf(window.toMillis()),
                String.valueOf(limit),
                System.currentTimeMillis() + "-" + UUID.randomUUID()
        );
        return Long.valueOf(1L).equals(allowed);
    }
}