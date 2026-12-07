package com.rapartment.common.exception;

import com.rapartment.common.result.Result;
import com.rapartment.common.result.ResultCodeEnum;

public class LeaseException extends RuntimeException{
    private final ResultCodeEnum code;
    public LeaseException(ResultCodeEnum code){
        super(code.getMessage());
        this.code = code;
    }
    public ResultCodeEnum getCode(){ return code; }
}
