package edu.campus.menu.book.common;

import lombok.AllArgsConstructor;
import lombok.Data;



@AllArgsConstructor
@Data
public class Result<T>
{
    private Integer code;
    //与 Auth 模块、网关保持一致：字段名为 msg
    private String msg;
    private T data;

    public static <T> Result<T>success(T data)
    {
        return new Result<>(200,"success",data);
    }
    public static <T> Result<T> fail(Errorcode ec) {return new Result<>(ec.getCode(), ec.getMessage(), null);}
    public static <T> Result<T> fail(Errorcode ec,String msg){return new Result<>(ec.getCode(),msg, null);}
}
