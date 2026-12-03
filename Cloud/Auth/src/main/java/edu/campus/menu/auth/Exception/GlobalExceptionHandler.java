package edu.campus.menu.auth.Exception;

import edu.campus.menu.auth.common.Errorcode;
import edu.campus.menu.auth.common.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler
{
    @ExceptionHandler(BusinssException.class)
    public Result<Void> handleBusiness(BusinssException e)
    {
        log.warn("[业务异常] code={}, msg={}", e.getErrorcode().getCode(), e.getMessage());
        return Result.fail(e.getErrorcode());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValid(MethodArgumentNotValidException e)
    {
        String msg=e.getBindingResult().getFieldErrors().stream()
                .findFirst().map(FieldError::getDefaultMessage).orElse("参数不合法");
        return Result.fail(Errorcode.PARAM_INVALID,msg);
    }
    @ExceptionHandler(Exception.class)
    public Result<Void> handleOther(Exception e)
    {
        log.error("[系统异常]",e);
        return Result.fail(Errorcode.SYSTEM_ERROR);
    }
}
