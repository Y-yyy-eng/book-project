package edu.campus.menu.book.entity;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderItem
{
    private Long id;
    private Long orderId;
    private Long bookId;
    private String title;
    private BigDecimal price;
    //购买数量
    private Integer qty;
    //小计
    private BigDecimal subtotal;
}