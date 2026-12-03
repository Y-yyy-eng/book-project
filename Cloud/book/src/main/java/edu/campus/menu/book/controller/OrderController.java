package edu.campus.menu.book.controller;

import edu.campus.menu.book.Exception.BusinssException;
import edu.campus.menu.book.DTO.CreateOrderRequest;
import edu.campus.menu.book.common.Errorcode;
import edu.campus.menu.book.common.PageResult;
import edu.campus.menu.book.common.Result;
import edu.campus.menu.book.common.bookConstants;
import edu.campus.menu.book.entity.Order;
import edu.campus.menu.book.entity.OrderQuery;
import edu.campus.menu.book.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class OrderController
{
    private final OrderService orderService;

    //创建订单
    @PostMapping(bookConstants.path.ORDER_BASE)
    public Result<Order> create(@RequestHeader(value = bookConstants.Header.USER_ID, required = false) Integer userId,
                                @RequestHeader(value = bookConstants.Header.USERNAME, required = false) String username,
                                @Valid @RequestBody CreateOrderRequest req)
    {
        return Result.success(orderService.create(requireLogin(userId), username, req));
    }

    //我的订单列表
    @GetMapping(bookConstants.path.ORDER_BASE)
    public Result<PageResult<Order>> list(@RequestHeader(value = bookConstants.Header.USER_ID, required = false) Integer userId,
                                          OrderQuery query)
    {
        return Result.success(orderService.pageForUser(requireLogin(userId), query));
    }

    //订单详情
    @GetMapping(bookConstants.path.ORDER_BASE + "/{id}")
    public Result<Order> detail(@RequestHeader(value = bookConstants.Header.USER_ID, required = false) Integer userId,
                                @PathVariable Long id)
    {
        return Result.success(orderService.detailForUser(requireLogin(userId), id));
    }

    //取消订单（仅待支付）
    @PatchMapping(bookConstants.path.ORDER_BASE + "/{id}/cancel")
    public Result<Order> cancel(@RequestHeader(value = bookConstants.Header.USER_ID, required = false) Integer userId,
                                @PathVariable Long id)
    {
        return Result.success(orderService.cancelByUser(requireLogin(userId), id));
    }

    private Integer requireLogin(Integer userId)
    {
        if (userId == null)
        {
            throw new BusinssException(Errorcode.UNAUTHORIZED);
        }
        return userId;
    }
}