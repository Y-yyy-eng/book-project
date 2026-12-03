package edu.campus.menu.book.security;

import edu.campus.menu.book.Exception.BusinssException;
import edu.campus.menu.book.common.Errorcode;
import edu.campus.menu.book.common.bookConstants;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AdminInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String role = request.getHeader(bookConstants.Header.USER_ROLE);
        if (!bookConstants.Header.ROLE_ADMIN.equalsIgnoreCase(role)) {
            throw new BusinssException(Errorcode.FORBIDDEN);
        }
        return true;
    }
}