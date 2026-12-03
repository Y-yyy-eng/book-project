package edu.campus.menu.auth.common;

import lombok.AllArgsConstructor;
import lombok.Data;

@AllArgsConstructor
@Data
public class Result<T>
{
    private Integer code;
    private String msg;
    private T data;
    public static <T> Result<T> success(T data)
    {
       return new Result<>(200,"success",data);
    }
    public static <T> Result<T> fail(Errorcode ec)
    {
      return new Result<>(ec.getCode(),ec.getMsg(),null);
    }
    public static <T> Result<T> fail(Errorcode ec,String msg)
    {
        return new Result<>(ec.getCode(),msg,null);
    }
}


