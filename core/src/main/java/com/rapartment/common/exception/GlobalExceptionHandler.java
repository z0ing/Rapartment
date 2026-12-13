package com.rapartment.common.exception;


import com.rapartment.common.result.Result;
import com.rapartment.common.result.ResultCodeEnum;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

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
}
