package edu.campus.menu.book.mapper;

import edu.campus.menu.book.entity.Book;
import edu.campus.menu.book.entity.BookQuery;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

@Mapper
public interface BookMapper
{
    //条件分页查询
    List<Book> selectPage(@Param("q")BookQuery q,@Param("offset") int offset,@Param("limit") int limit);
    //同条件计数
    long countPage(@Param("q") BookQuery q);

    Book selectById(@Param("id")Long id);

    List<Book> selectHot(@Param("limit")int limit);

    int countByIsbn(@Param("isbn") String isbn, @Param("excludeId") Long excludeId);

    int insert(Book book);

    int update(Book book);

    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    //扣减库存：WHERE stock >= qty 是防超卖的最后一道闸门，返回 0 表示库存不足
    int deductStock(@Param("id") Long id, @Param("qty") int qty);

    //取消订单时回补库存
    int restoreStock(@Param("id") Long id, @Param("qty") int qty);

    int deleteById(@Param("id") Long id);

    //批量查书
    List<Book> selectByIds(@Param("ids") Collection<Long> ids);
}
