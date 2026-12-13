package com.rapartment.common.exception;


import com.rapartment.common.result.Result;
import com.rapartment.common.result.ResultCodeEnum;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    public Result handle(Exception e) {
        e.printStackTrace();
        return Result.fail();
    }

    @ExceptionHandler(LeaseException.class)
    public Result handle(LeaseException e) {
        String message = e.getMessage();
        ResultCodeEnum rc = e.getCode();
        e.printStackTrace();
        return Result.fail(rc.getCode(), rc.getMessage());
    }

    /**
     * 超限文件在 DispatcherServlet 解析 multipart 时就被拦下，此时还没定到任何 handler 方法，
     * 所以控制器里写 @ExceptionHandler 接不住（实测过：落到下面的 Exception 兜底返 201），
     * 只能在 advice 这一层翻译。
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result handle(MaxUploadSizeExceededException e) {
        return Result.fail(ResultCodeEnum.FILE_TOO_LARGE.getCode(), ResultCodeEnum.FILE_TOO_LARGE.getMessage());
    }
}
