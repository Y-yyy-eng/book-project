package edu.campus.menu.book.controller;


import edu.campus.menu.book.common.PageResult;
import edu.campus.menu.book.common.Result;
import edu.campus.menu.book.common.bookConstants;
import edu.campus.menu.book.entity.Order;
import edu.campus.menu.book.entity.OrderQuery;
import edu.campus.menu.book.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AdminOrderController
{
    private final OrderService orderService;
    @GetMapping(bookConstants.path.ADMIN_ORDERS)
    public Result<PageResult<Order>> list(OrderQuery q)
    {
        return Result.success(orderService.page(q));
    }

    @GetMapping(bookConstants.path.ADMIN_ORDERS+"/{id}")
    public Result<Order> detail(@PathVariable Long id)
    {
        return Result.success(orderService.detail(id));
    }

    //Pathch请求 更新资源的部分内容
    @PatchMapping(bookConstants.path.ADMIN_ORDERS + "/{id}/pay")
    public Result<Order> pay(@PathVariable Long id) {
        return Result.success(orderService.pay(id));
    }

    @PatchMapping(bookConstants.path.ADMIN_ORDERS + "/{id}/ship")
    public Result<Order> ship(@PathVariable Long id) {
        return Result.success(orderService.ship(id));
    }

    @PatchMapping(bookConstants.path.ADMIN_ORDERS + "/{id}/complete")
    public Result<Order> complete(@PathVariable Long id) {
        return Result.success(orderService.complete(id));
    }

    @PatchMapping(bookConstants.path.ADMIN_ORDERS + "/{id}/cancel")
    public Result<Order> cancel(@PathVariable Long id) {
        return Result.success(orderService.cancel(id));
    }
}
