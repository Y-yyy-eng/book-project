package edu.campus.menu.auth.DTO;

import lombok.Data;

@Data
public class UserQuery
{
    private Integer page = 1;
    private Integer size = 10;
    private String keyword;
    private String role;
    //账号状态
    private Integer status;

    public int page() { return page == null || page < 1 ? 1 : page; }

    public int size() {
        int s = size == null || size < 1 ? 10 : size;
        return Math.min(s, 100);
    }

    public int offset() { return (page() - 1) * size(); }
}