package edu.campus.menu.book.DTO;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CartItemRequest
{
    @NotNull(message = "图书id不能为空")
    private Long bookId;

    @NotNull(message = "数量不能为空")
    @Min(value = 1,message = "至少一本")
    @Max(value = 99,message = "数量最多99本")
    private Integer qty;
}
