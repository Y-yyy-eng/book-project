package edu.campus.menu.auth.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class User
{
    private Integer id;
    private String username;
    private String email;
    private String password;
    private String role;
    /** 1=启用，0=禁用 */
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
