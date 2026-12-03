package edu.campus.menu.book.controller;

import edu.campus.menu.book.Exception.BusinssException;
import edu.campus.menu.book.common.Errorcode;
import edu.campus.menu.book.common.Result;
import edu.campus.menu.book.common.bookConstants;
import edu.campus.menu.book.entity.Cart;
import edu.campus.menu.book.DTO.CartItemRequest;
import edu.campus.menu.book.DTO.CartMergeRequest;
import edu.campus.menu.book.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class CartController
{
    private final CartService cartService;

    @GetMapping(bookConstants.path.CART_BASE)
    public Result<Cart> view(@RequestHeader(value = bookConstants.Header.USER_ID, required = false) Integer userId)
    {
        return Result.success(cartService.view(requireLogin(userId)));
    }

    @GetMapping(bookConstants.path.CART_BASE + "/count")
    public Result<Integer> count(@RequestHeader(value = bookConstants.Header.USER_ID, required = false) Integer userId)
    {
        return Result.success(cartService.count(requireLogin(userId)));
    }

    @PostMapping(bookConstants.path.CART_BASE + "/items")
    public Result<Cart> add(@RequestHeader(value = bookConstants.Header.USER_ID, required = false) Integer userId,
                            @Valid @RequestBody CartItemRequest req)
    {
        return Result.success(cartService.addItem(requireLogin(userId), req.getBookId(), req.getQty()));
    }

    @PutMapping(bookConstants.path.CART_BASE + "/items/{bookId}")
    public Result<Cart> update(@RequestHeader(value = bookConstants.Header.USER_ID, required = false) Integer userId,
                               @PathVariable Long bookId,
                               @RequestParam Integer qty)
    {
        return Result.success(cartService.updateQty(requireLogin(userId), bookId, qty));
    }

    @DeleteMapping(bookConstants.path.CART_BASE + "/items/{bookId}")
    public Result<Cart> remove(@RequestHeader(value = bookConstants.Header.USER_ID, required = false) Integer userId,
                               @PathVariable Long bookId)
    {
        return Result.success(cartService.removeItem(requireLogin(userId), bookId));
    }

    @DeleteMapping(bookConstants.path.CART_BASE)
    public Result<Void> clear(@RequestHeader(value = bookConstants.Header.USER_ID, required = false) Integer userId)
    {
        cartService.clear(requireLogin(userId));
        return Result.success(null);
    }

    @PostMapping(bookConstants.path.CART_BASE + "/merge")
    public Result<Cart> merge(@RequestHeader(value = bookConstants.Header.USER_ID, required = false) Integer userId,
                              @Valid @RequestBody CartMergeRequest req)
    {
        return Result.success(cartService.merge(requireLogin(userId), req.getItems()));
    }

    //绕过网关直连 8082 时兜底，正常链路一定带 X-User-Id
    private Integer requireLogin(Integer userId)
    {
        if (userId == null)
        {
            throw new BusinssException(Errorcode.UNAUTHORIZED);
        }
        return userId;
    }
}