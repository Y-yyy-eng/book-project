package edu.campus.menu.auth.mapper;

import edu.campus.menu.auth.DTO.UserQuery;

import edu.campus.menu.auth.DTO.UserVo;
import edu.campus.menu.auth.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserMapper
{

   User selectByAccount(@Param("account") String account);

   int insert(User user);

   //注册时查重；并发安全仍由 username/email 唯一索引兜底
   int countByUsername(@Param("username") String username);

   int countByEmail(@Param("email") String email);

   List<UserVo> selectPage(@Param("q") UserQuery q, @Param("offset") int offset, @Param("limit") int limit);

   long countPage(@Param("q") UserQuery q);

   User selectById(@Param("id") Integer id);

   int updateStatus(@Param("id") Integer id, @Param("status") Integer status);

   int updateRole(@Param("id") Integer id, @Param("role") String role);

   long countAdmins(@Param("excludeId") Integer excludeId);
}