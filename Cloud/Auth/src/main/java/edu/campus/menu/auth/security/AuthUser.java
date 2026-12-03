package edu.campus.menu.auth.security;

import edu.campus.menu.auth.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;


//Listof() 快速创建不可变列表不能add等操作


/**
 *自定义userdetails实现
 * 把业务系统里的 User 实体，适配成 Spring Security 能识别的“认证主体/当前登录用户”。
 * */
public class AuthUser extends org.springframework.security.core.userdetails.User implements UserDetails {

    private final Integer id;

    //从数据库用户实体构建
    public AuthUser(User user) {
        super(
                user.getUsername(),
                user.getPassword(),
                Integer.valueOf(1).equals(user.getStatus()),
                true,
                true,
                true,
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole()))
                //SimpleGrantedAuthority权限字符串容器
        );
        this.id = user.getId();
    }

    /**
     *jwt无状态信息构建  GrantedAuthority代表了授予某个认证主题一项权限或者角色
     * 为什么要用集合--一个用户有时不止一个权限
     * */
    public AuthUser(Integer id, String username, Collection<? extends GrantedAuthority> authorities) {
        super(username, "", authorities);
        this.id = id;
    }

    public Integer getId() {
        return id;
    }
}