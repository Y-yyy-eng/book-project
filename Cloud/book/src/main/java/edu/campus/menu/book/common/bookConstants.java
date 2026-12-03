package edu.campus.menu.book.common;

import java.time.Duration;

public class bookConstants
{
    public static final class path
    {
        public static final String BOOK_BASE = "/api/books";
        public static final String CATEGORY_BASE = "/api/categories";
        //管理端前缀
        public static final String ADMIN_BASE = "/api/admin";
        public static final String ADMIN_BOOKS = ADMIN_BASE + "/books";
        public static final String ADMIN_CATEGORIES = ADMIN_BASE + "/categories";
        public static final String ADMIN_ORDERS=ADMIN_BASE+"/orders";
        public static final String CART_BASE="/api/cart";
        public static final String ORDER_BASE="/api/orders";
    }

    public static final class Cache
    {
        //图书详情缓存前缀
        public static final String BOOK_DETAIL = "book:detail";
        public static final String BOOK_HOT = "book:hot";
        public static final String CATEGORY_LIST = "book:category";
    }
    public static final class Header
    {
        public static final String USER_ID="X-User-Id";
        public static final String USER_ROLE="X-User-Role";
        public static final String USERNAME="X-Username";
        //管理员角色值
        public static final String ROLE_ADMIN = "ADMIN";
    }

   public static final class Cart
    {
        private static final String USER_PREFIX = "cart:user:";
        //Redis Hash 里用来"占位"的字段：让空购物车也能被缓存，区分"未缓存"和"已缓存但为空"
        public static final String META_FIELD = "__meta__";
        //单个商品最大购买数量
        public static final int MAX_QTY = 99;
        //登录用户购物车缓存有效期
        public static final Duration TTL = Duration.ofDays(30);

        public static String userKey(Integer id){return USER_PREFIX+id;}
    }

    public static final class OrderRule
    {
        //Redis 库存预扣：stock:book:{bookId} -> 剩余库存
        public static final String STOCK_PREFIX = "stock:book:";
        //Redis 订单过期标记：order:expire:{orderId}
        public static final String EXPIRE_PREFIX = "order:expire:";
        //待支付超时时间（分钟）
        public static final int PAY_TIMEOUT_MINUTES = 30;

        public static final String STATUS_PENDING = "pending";
        public static final String STATUS_PAID = "paid";
        public static final String STATUS_SHIPPED = "shipped";
        public static final String STATUS_DONE = "done";
        public static final String STATUS_CANCEL = "cancel";

        public static String stockKey(Long bookId){return STOCK_PREFIX + bookId;}
        public static String expireKey(Long orderId){return EXPIRE_PREFIX + orderId;}
    }
}
