package edu.campus.menu.auth.security;


import edu.campus.menu.auth.Exception.BusinssException;
import edu.campus.menu.auth.common.Errorcode;
import edu.campus.menu.auth.common.authConstants;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;


/**
 * 拦截器具体实现
 * HandlerInterceptor 拦截器接口
 * 用于在请求进入 Controller 前、执行后、以及整个请求完成后插入自定义逻辑
 * 当请求命中 /admin/** 时，放行还是拒绝"
 * */
@Component
public class AdminInterceptor implements HandlerInterceptor
{
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,Object handle)
    {
        String role=request.getHeader(authConstants.Header.USER_ROLE);
        if(authConstants.Header.ROLE_ADMIN.equalsIgnoreCase(role))
        {
            return true;
        }

        //当前请求的认证状态"的载体  getAuthentication() 当前请求是谁有什么权限的入口
        Authentication authentication= SecurityContextHolder.getContext().getAuthentication();
        //anymatch短路匹配找到就返回
        boolean isAdmin=authentication!=null && authentication.getAuthorities().stream()
                .anyMatch(a->("ROLE_"+authConstants.Header.ROLE_ADMIN).equals(a.getAuthority()));
        if(!isAdmin)
        {
            throw new BusinssException(Errorcode.FORBIDDEN);
        }
        return true;
    }
}
