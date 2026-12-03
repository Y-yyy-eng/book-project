package edu.campus.menu.book.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class Order
{
    private Long id;
    //订单号
    private String orderNo;
    private Integer userId;
    private String username;
    private BigDecimal totalAmount;
    private BigDecimal payAmount;
    private String status;
    private String receiverName;
    private String receiverPhone;
    private String receiverAddress;
    private Integer itemCount;
    private LocalDateTime createTime;
    //支付截止时间，超过后自动取消
    private LocalDateTime expireTime;
    private LocalDateTime updateTime;
    //订单明细列表
    private List<OrderItem> items;
}
