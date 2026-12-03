package edu.campus.menu.auth.DTO;

import lombok.Data;
import java.time.LocalDateTime;


/**
 * 视图对象
 * 把用户信息返回给前端
 * */
@Data
public class UserVo
{
  private Integer id;
  private String username;
  private String email;
  private String role;

  private Integer status;

  private LocalDateTime createTime;
  private LocalDateTime updateTime;
}
