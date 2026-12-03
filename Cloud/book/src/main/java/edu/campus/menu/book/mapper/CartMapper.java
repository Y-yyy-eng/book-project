package edu.campus.menu.book.mapper;

import edu.campus.menu.book.entity.CartItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CartMapper
{
    List<CartItem> selectByUser(@Param("userId") Integer userId);
    Integer selectQty(@Param("userId") Integer userId,@Param("bookId") Long bookId);
    int addQty(@Param("userId") Integer userId, @Param("bookId") Long bookId,
               @Param("qty") int qty, @Param("cap") int cap);
    int setQty(@Param("userId") Integer userId, @Param("bookId") Long bookId, @Param("qty") int qty);

    int deleteOne(@Param("userId") Integer userId, @Param("bookId") Long bookId);

    int deleteAll(@Param("userId") Integer userId);

    int countItems(@Param("userId") Integer userId);
}
