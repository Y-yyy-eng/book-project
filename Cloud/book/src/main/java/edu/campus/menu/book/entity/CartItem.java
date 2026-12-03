package edu.campus.menu.book.entity;

import lombok.Data;

import java.math.BigDecimal;


/**
 * 购物车条目实体类
 * */
@Data
public class CartItem
{
    private Long bookId;
    private String title;
    private String author;
    //图书封面url
    private String cover;
    private BigDecimal price;
    private Integer stock;
    //图书状态：1上架 0下架
    private Integer status;
    //购买数量
    private Integer qty;
    //小计
    private BigDecimal subtotal;
    //是否可结算：上架且库存足够
    private Boolean available;
}
