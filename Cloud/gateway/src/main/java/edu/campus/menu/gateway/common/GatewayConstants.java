package edu.campus.menu.gateway.common;

public final class GatewayConstants
{
    public static final class Header
    {
        private Header(){}
        public static final String USER_ID = "X-User-Id";
        public static final String USERNAME = "X-Username";
        public static final String USER_ROLE = "X-User-Role";
    }

    public static final class RedisKey
    {
        private RedisKey(){}
        private static final String PREFIX = "auth:";
        private static final String ACCESS = "access:";
        private static final String RATE_LIMIT = "ratelimit:";

        public static String accessToken(String id,String jti)
        {
            return PREFIX+ACCESS+id+":"+jti;
        }
        public static String getRateLimit(String type,String clientId)
        {
            return PREFIX+RATE_LIMIT+type+":"+clientId;
        }
    }
}
