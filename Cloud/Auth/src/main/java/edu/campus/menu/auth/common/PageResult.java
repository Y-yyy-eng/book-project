package edu.campus.menu.auth.common;

import lombok.Data;

import java.util.List;


/**
 * 分页结果封装类
 */
@Data
public class PageResult<T>
{
    //总记录数
    private long total;
    //当前页码
    private int page;
    private int size;
    //总页数
    private long pages;
    private List<T> records;

    public static <T> PageResult<T> of(long total, int page, int size, List<T> records) {
        PageResult<T> r = new PageResult<>();
        r.total = total;
        r.page = page;
        r.size = size;
        r.pages = size == 0 ? 0 : (total + size - 1) / size;
        r.records = records;
        return r;
    }
}
