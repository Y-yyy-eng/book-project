package edu.campus.menu.auth.security;

import edu.campus.menu.auth.common.authConstants;
import edu.campus.menu.auth.Exception.BusinssException;
import edu.campus.menu.auth.common.Errorcode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;




/**
 * 登录失败次数限制 账号锁定
 * */

@Service
@RequiredArgsConstructor
public class LoginAttemptService
{
    private static final int MAX_FAILURES = 5; //最大失败次数
    private static final Duration FAILURE_WINDOW = Duration.ofMinutes(10);  //失败计数窗口
    private static final Duration LOCK_DURATION = Duration.ofMinutes(5); //锁定时长

    private final StringRedisTemplate redis;

    private String normalize(String username) {
        return username == null ? "" : username.trim().toLowerCase();
    }

    //登录前检查锁定key是否存在
    public void  assertNotLocked(String username)
    {
        //静态内部类的静态方法属于这个类本身，不依赖任何实例
        String key = authConstants.RedisKeys.loginLock(normalize(username));
        //避免 hasKey 返回 null 时拆箱 NPE
        if(Boolean.TRUE.equals(redis.hasKey(key)))
        {
            throw new BusinssException(Errorcode.ACCOUNT_LOCKED);
        }
    }

    //记录一次失败
    public void recordFailure(String username)
    {
        String normalized=normalize(username);
        String failureKey=authConstants.RedisKeys.loginFailure(normalized);
        //原子自增 把 failureKey 对应的值加 1，并返回加完之后的值 key不存在就当作0 +1再返回
        Long failures=redis.opsForValue().increment(failureKey);

        //第一次设过期
        if(failures!=null && failures==1L)
        {
            redis.expire(failureKey,FAILURE_WINDOW);
        }

        if(failures!=null && failures>=MAX_FAILURES)
        {
            redis.opsForValue().set(
                    authConstants.RedisKeys.loginLock(normalized),
                    "1",
                    LOCK_DURATION
            );
            redis.delete(failureKey);
        }
    }
    //重置
    public void reset(String username)
    {
        String normalized=normalize(username);
        redis.delete(authConstants.RedisKeys.loginFailure(normalized));
        redis.delete(authConstants.RedisKeys.loginLock(normalized));
    }

}
