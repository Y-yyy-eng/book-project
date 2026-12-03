package edu.campus.menu.book.DTO;


import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.List;

@Data
public class CreateOrderRequest
{
    /**
     * 要购买的商品。传了就用它（立即购买 / 勾选结算），
     * 不传则取当前用户购物车里的全部商品。
     */

    @Valid
    private List<Item> items;

    @NotBlank(message="收货人姓名不能为空")
    @Size(max = 64,message = "收货人姓名过长")
    private String receiverName;

    @NotBlank(message = "收货人电话号码不能为空")
    @Size(max=32,message = "电话号码过长")
    private String receiverPhone;

    @NotBlank(message = "收货地址不能为空")
    @Size(max = 255, message = "收货地址过长")
    private String receiverAddress;

    @Data
    public static class Item
    {
        //数值类型只能用 @NotNull，@NotBlank 只适用于 String
        @NotNull(message ="图书id不能为空")
        private Long id;

        @NotNull(message = "数量不能为空")
        @Min(value = 1,message = "数量至少1本")
        @Max(value=99,message = "数量最多99本")
        private Integer qty;
    }

}
