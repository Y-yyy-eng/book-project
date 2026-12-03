package edu.campus.menu.gateway.util;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Component("customRedisRateLimiter")
@RequiredArgsConstructor
public class RedisRateLimiter {

    private static final DefaultRedisScript<Long> SCRIPT = new DefaultRedisScript<>();

    static {
        SCRIPT.setResultType(Long.class);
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

    private final ReactiveRedisTemplate<String, String> redis;

    public Mono<Boolean> tryAcquire(String key, int limit, Duration window) {
        long now = System.currentTimeMillis();
        String member = now + "-" + UUID.randomUUID();

        return redis.execute(SCRIPT,
                        List.of(key),
                        List.of(
                                String.valueOf(now),
                                String.valueOf(window.toMillis()),
                                String.valueOf(limit),
                                member
                        ))
                .next()
                .map(result -> Long.valueOf(1L).equals(result))
                .defaultIfEmpty(false);
    }
}