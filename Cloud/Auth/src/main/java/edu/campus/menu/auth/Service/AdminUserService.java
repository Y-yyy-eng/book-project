package edu.campus.menu.auth.Service;

import edu.campus.menu.auth.DTO.UserQuery;
import edu.campus.menu.auth.DTO.UserVo;
import edu.campus.menu.auth.Exception.BusinssException;
import edu.campus.menu.auth.common.Errorcode;
import edu.campus.menu.auth.common.PageResult;
import edu.campus.menu.auth.entity.User;
import edu.campus.menu.auth.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.Locale;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class AdminUserService
{
    private final UserMapper userMapper;
   public PageResult<UserVo> page(UserQuery query)
   {
       UserQuery uq=query==null?new UserQuery():query;
       long total=userMapper.countPage(uq);
       if(total==0)
       {
           return PageResult.of(0,uq.page(),uq.size(), Collections.emptyList());
       }
       return PageResult.of(total,uq.page(),uq.size(),userMapper.selectPage(uq, uq.offset(),uq.size()));
   }

   /**
    * currentUserId 当前发起这次操作的登录用户的 ID
    * id --被操作的用户id
    * */
    @Transactional
    public UserVo changeStatus(Integer id, Integer status, Integer currentUserId)
   {
       if(status==null||(status!=0 && status!=1))
       {
           throw new BusinssException(Errorcode.PARAM_INVALID);
       }
       User user=requireUser(id);
       //空安全对象比较方法
       if(Objects.equals(id,currentUserId))
       {
           throw new BusinssException(Errorcode.SELF_OPERATION_FORBIDDEN);
       }
       if((status==0 && "ADMIN".equals(user.getRole()) && userMapper.countAdmins(id)==0))
       {
           throw new BusinssException(Errorcode.LAST_ADMIN_FORBIDDEN);
       }
       userMapper.updateStatus(id,status);
       return toVO(userMapper.selectById(id));
   }

    @Transactional
    public UserVo changeRole(Integer id,String role,Integer currentUserId)
    {
        String target=role==null?"":role.trim().toUpperCase(Locale.ROOT);
        if(!"ADMIN".equals(target)&&!"USER".equals(target))
        {
            throw new BusinssException(Errorcode.PARAM_INVALID);
        }
        User user=requireUser(id);
        if(Objects.equals(id,currentUserId))
        {
            throw new BusinssException(Errorcode.SELF_OPERATION_FORBIDDEN);
        }
        //保证系统至少有一个管理员
        if("ADMIN".equals(user.getRole()) && "USER".equals(target) && userMapper.countAdmins(id)==0)
        {
            throw new BusinssException(Errorcode.LAST_ADMIN_FORBIDDEN);
        }
       userMapper.updateRole(id, target);
        return toVO(userMapper.selectById(id));
    }

   private User requireUser(Integer id)
   {
       User user=id==null?null:userMapper.selectById(id);
       if(user==null)
       {
           throw new BusinssException(Errorcode.USER_NOT_FOUND);
       }
       return user;
   }

    private UserVo toVO(User user) {
        UserVo vo = new UserVo();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setEmail(user.getEmail());
        vo.setRole(user.getRole());
        vo.setStatus(user.getStatus());
        vo.setCreateTime(user.getCreateTime());
        vo.setUpdateTime(user.getUpdateTime());
        return vo;
    }
}
