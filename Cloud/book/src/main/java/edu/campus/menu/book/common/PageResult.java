package edu.campus.menu.book.common;

import lombok.Data;

import java.util.List;


/**
 * 分页返回结果
 * 返回总页数和当前页数据
 * */
@Data
public class PageResult<T> {

    //总记录数
    private long total;
    //当前页码
    private int page;
    //每页条数
    private int size;
    //总页数
    private long pages;
    //当前页的数据列表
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