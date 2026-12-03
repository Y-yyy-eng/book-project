package edu.campus.menu.auth.common;


//认证模块常量定义类 统一管理
public final class authConstants
{
    private authConstants()
    {}

    //认证接口路径常量
    public static final class Paths
    {
        public static final String BASE = "/api/auth";
        public static final String LOGIN = BASE + "/login";
        public static final String REGISTER = BASE + "/register";
        public static final String CAPTCHA = BASE + "/captcha";
        public static final String REFRESH = BASE + "/refresh";
        public static final String LOGOUT = BASE + "/logout";

        public static final String ADMIN_BASE = "/api/admin";
        public static final String ADMIN_USERS = ADMIN_BASE + "/users";
        private Paths(){}
    }

    //网关校验 JWT 后注入的身份头
    public static final class Header
    {
        public static final String USER_ID = "X-User-Id";
        public static final String USER_ROLE = "X-User-Role";
        public static final String ROLE_ADMIN = "ADMIN";
        private Header(){}
    }

    //redis key命名规则
    public static final class RedisKeys
    {
        private static final String PREFIX="auth:";

        //限流
        public static String rateLimit(String type,String clientId)
        {
            return PREFIX + "ratelimit:" + type + ":" + clientId;
        }

        //图形验证码答案，value 存验证码文本，带 TTL，验证后立即删除
        public static String captcha(String captchaKey)
        {
            return PREFIX + "captcha:" + captchaKey;
        }

        //登录失败计数key
        public static String loginFailure(String username)
        {
            return PREFIX+"login:fail:"+username;
        }
        //锁定标记key
        public static String loginLock(String username)
        {
            return PREFIX+"login:lock:"+username;
        }

        public static String access(String userId,String jti)
        {
            return PREFIX+"access:"+userId+":"+jti;
        }

        //存token对应hash的元数据，不明文存token
        public static String refresh(String tokenHash)
        {
            return PREFIX+"refresh:token:"+tokenHash;
        }

        //生成令牌家族key
        public static String refreshFamily(String familyId) {
            return PREFIX + "refresh:family:" + familyId;
        }
        private RedisKeys(){}
    }
}
