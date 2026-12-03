package edu.campus.menu.book.common;


import lombok.Getter;

@Getter
public enum Errorcode
{
    PARAM_INVALID(400, "参数不合法"),
    UNAUTHORIZED(4015, "未授权访问，请先登录"),
    FORBIDDEN(4030, "无权限执行该操作"),
    BOOK_NOT_FOUND(4040, "图书不存在或已下架"),
    CATEGORY_NOT_FOUND(4041, "分类不存在"),
    CATEGORY_NAME_EXISTS(4092, "分类名称已存在"),
    CATEGORY_HAS_BOOKS(4093, "该分类下存在图书，无法删除"),
    ISBN_EXISTS(4094, "该ISBN已存在"),
    ORDER_NOT_FOUND(4042, "订单不存在"),
    ORDER_STATUS_INVALID(4095, "订单当前状态不允许该操作"),
    CART_ITEM_NOT_FOUND(4044, "购物车中没有这件商品"),
    STOCK_NOT_ENOUGH(4096, "库存不足"),
    BOOK_OFF_SHELF(4097, "图书已下架"),
    SYSTEM_ERROR(5000, "系统繁忙，请稍后再试");


    private int code;
    private String message;
    private Errorcode(int code,String message)
    {
        this.code=code;
        this.message=message;
    }

}
