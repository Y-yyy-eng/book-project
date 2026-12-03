package edu.campus.menu.book.entity;


import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;


/**
 * 某个用户购物车的整体汇总
 * */
@Data
public class Cart
{
    private List<CartItem> items = new ArrayList<>();
    private int totalQty;
    private BigDecimal totalAmount=BigDecimal.ZERO;
}
