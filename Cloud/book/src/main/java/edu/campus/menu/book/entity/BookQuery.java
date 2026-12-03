package edu.campus.menu.book.entity;


import lombok.Data;

//图书列表查询的参数对象
@Data
public class BookQuery
{
    /**
     * 页码每页条数
     * */
    private Integer page=1;
    private Integer size=10;
    private String title;
    private Long categoryId;
    private Boolean hot;
    private Integer status;
    //排序：default / price-asc / price-desc / sales / rating
    private String sort;

    public int offset() {
        return (page() - 1) * limit();
    }

    public int limit() {
        int s = size == null || size < 1 ? 10 : size;
        return Math.min(s, 100);
    }

    public int page() {
        return page == null || page < 1 ? 1 : page;
    }
}
