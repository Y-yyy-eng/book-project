package edu.campus.menu.auth.controller;


import edu.campus.menu.auth.DTO.UserQuery;
import edu.campus.menu.auth.DTO.UserVo;
import edu.campus.menu.auth.Service.AdminUserService;
import edu.campus.menu.auth.common.PageResult;
import edu.campus.menu.auth.common.Result;
import edu.campus.menu.auth.common.authConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RequiredArgsConstructor
@RestController
public class AdminUserController
{
    private final AdminUserService adminUserService;

    @GetMapping(authConstants.Paths.ADMIN_USERS)
    public Result<PageResult<UserVo>> list(UserQuery q)
    {
        return Result.success(adminUserService.page(q));
    }

    @PatchMapping(authConstants.Paths.ADMIN_USERS+"/{id}/status")
    public Result<UserVo> changeStatus(@PathVariable Integer id,
                                                   @RequestParam Integer status,
                                                   @RequestHeader(value = authConstants.Header.USER_ID,required = false) Integer currentUserId)
    {
        return Result.success(adminUserService.changeStatus(id,status,currentUserId));
    }

    @PatchMapping(authConstants.Paths.ADMIN_USERS+"/{id}/role")
    public Result<UserVo> changeRole(@PathVariable Integer id,
                                     @RequestParam String role,
                                     @RequestHeader(value = authConstants.Header.USER_ID,required = false) Integer currentUserId)
    {
        return Result.success(adminUserService.changeRole(id, role, currentUserId));
    }


}
