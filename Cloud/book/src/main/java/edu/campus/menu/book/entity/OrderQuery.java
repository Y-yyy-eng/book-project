package edu.campus.menu.book.entity;

import lombok.Data;

/**
 * 分页查询--查询参数对象
 * 把前端传来的 page/size 规范化成 SQL LIMIT 需要的 offset 和 size
 * */
@Data
public class OrderQuery
{
    private Integer page;
    private Integer size;
    //订单状态筛选
    private String status;
    //关键词搜索
    private String keyword;

    public int page()
    {
        return page==null || page<1?1:page;
    }
    public int size() {
        int s = (size == null || size < 1) ? 10 : size;
        return Math.min(s, 100);
    }
    public int offset() { return (page() - 1) * size(); }
}
