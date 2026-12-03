package edu.campus.menu.book.DTO;


import edu.campus.menu.book.entity.CartItem;
import jakarta.validation.Valid;
import lombok.Data;

import java.util.List;

@Data
public class CartMergeRequest
{
    @Valid
    private List<CartItemRequest> items;
}
