package edu.campus.menu.auth.Service;

import edu.campus.menu.auth.DTO.LoginRequest;
import edu.campus.menu.auth.DTO.RefreshRequest;
import edu.campus.menu.auth.DTO.RegisterRequest;
import edu.campus.menu.auth.DTO.TokenResponse;
import edu.campus.menu.auth.Exception.BusinssException;
import edu.campus.menu.auth.common.Errorcode;
import edu.campus.menu.auth.entity.User;
import edu.campus.menu.auth.mapper.UserMapper;
import edu.campus.menu.auth.security.AuthUser;
import edu.campus.menu.auth.security.JwtTokenService;
import edu.campus.menu.auth.security.LoginAttemptService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.apache.el.parser.Token;
import org.apache.ibatis.exceptions.PersistenceException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;

@Service
@RequiredArgsConstructor
public class AuthService
{
    private static final String DEFAULT_ROLE="USER";
    private static final int ENABLED=1;

    private final AuthenticationManager authenticationManager;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final LoginAttemptService loginAttemptService;
    private final CaptchaService captchaService;

    @Transactional
    public TokenResponse register(RegisterRequest register)
    {
       String username=register.username().trim();
       String email=register.email().trim();

       captchaService.verify(register.captchaKey(),register.captchaCode());

       if(!register.password().equals(register.confirmPassword()))
       {
           throw new BusinssException(Errorcode.PASSWORD_MISMATCH);
       }

       //查重
        if(userMapper.countByEmail(email)>0)
        {
            throw new BusinssException(Errorcode.USER_EXISTS);
        }
        if(userMapper.countByUsername(username)>0)
        {
            throw new BusinssException(Errorcode.USER_EXISTS);
        }

        User  user=new User();
        user.setUsername(username);
        user.setEmail(email);
        //加密密码
        user.setPassword(passwordEncoder.encode(register.password()));
        user.setRole(DEFAULT_ROLE);
        user.setStatus(ENABLED);

        try{
            userMapper.insert(user);
        }
        //DuplicateKeyException 数据库crud时违反唯一性约束
        catch (DuplicateKeyException e)
        {
            throw new BusinssException(Errorcode.USER_EXISTS);
        }
        //持久层框架异常 mybatis jpa
        catch (PersistenceException e)
        {
           if(isDuplicateKey(e))
           {
               throw new BusinssException(Errorcode.USER_EXISTS);
           }
           throw new BusinssException(Errorcode.SYSTEM_ERROR);
        }
        return jwtTokenService.issueToken(new AuthUser(user));
    }

    /**
     * UsernamePasswordAuthenticationToken --authentication接口实现类
     * 承载“用户名/密码”认证信息。它既可以被用作“未认证的认证请求”，
     * 也可以被用作“认证成功后的认证结果”。
     * 本身无逻辑，只承载认证信息
     * */

    public TokenResponse login(LoginRequest request)
    {
         String count=request.account().trim();
         loginAttemptService.assertNotLocked(count);
         try
         {
             /**
              * 校验用户名密码是否合法。--不会自动登陆
              *  通过，返回一个已经认证的 Authentication
              * 调用 UserDetailsService 根据用户名加载用户信息
              * 用 PasswordEncoder 比对数据库中的密码和传入密码；
              * 检查用户是否禁用、锁定、过期等
              * */
             Authentication authentication=authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(count,request.password()));
             AuthUser authuser=(AuthUser) authentication.getPrincipal();

             loginAttemptService.reset(count);
             return jwtTokenService.issueToken(authuser);
         }
         //用户名或密码不正确
         catch (BadCredentialsException e)
         {
            loginAttemptService.recordFailure(count);
            throw new BusinssException(Errorcode.BAD_CREDENTIALS);
         }
         //用户已禁用
         catch (DisabledException e)
         {
             throw new BusinssException(Errorcode.ACCOUNT_DISABLED);
         }
         //账号锁定
         catch (LockedException e)
         {
             throw new BusinssException(Errorcode.ACCOUNT_LOCKED);
         }
    }

    /**
     *
     * */
    public TokenResponse refresh (RefreshRequest request)
    {

        return jwtTokenService.rotate(request.refreshToken());
    }

    /**
     * 登出功能
     * 将两个token撤销
     * */
    public void logout(HttpServletRequest request, RefreshRequest body)
    {
        String auth=request.getHeader("Authorization");
        if(auth==null || auth.startsWith("Bearer"))
        {
            throw new BusinssException(Errorcode.TOKEN_INVALID);
        }
        String accessToken=auth.substring("Bearer".length()).trim();
        String refreshToken=body==null?null:body.refreshToken();

        jwtTokenService.revoke(accessToken,refreshToken);
    }

    /**
     * 重复遍历异常链 getCause()->... ->null
     * 重复健异常
     * Throwable -- 所有错误和异常的超类
     * */
    private boolean isDuplicateKey(Throwable throwable)
    {
        Throwable current=throwable;
        while(current!=null)
        {
            //23000 sql状态码 --重复数据插入，主键冲突等异常
            if(current instanceof SQLException sqlException && "23000".equals(sqlException.getSQLState()))
            {
                return true;
            }
            //getCause()返回导致当前异常的原因
            current=current.getCause();
        }
        return false;
    }
}
