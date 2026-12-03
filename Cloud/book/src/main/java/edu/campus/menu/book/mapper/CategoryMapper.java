package edu.campus.menu.book.mapper;

import edu.campus.menu.book.entity.Category;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CategoryMapper
{
    List<Category> selectAll();
    List<Category> selectEnabled();

    Category selectById(@Param("id")Long id);

    //名称唯一性校验
    int countByName(@Param("name") String name, @Param("excludeId") Long excludeId);

    int countBooks(@Param("categoryId") Long categoryId);

    int insert(Category category);

    int update(Category category);

    int deleteById(@Param("id") Long id);
}
