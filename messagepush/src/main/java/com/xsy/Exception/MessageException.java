package com.xsy.Exception;

import com.xsy.enums.ExceptionEnums;


/*
自定义异常
 */
public class MessageException extends RuntimeException {
    /*
     * 错误码
     */
    private final int code;


    public MessageException(int code ,String message) {
        super(message);
        this.code = code;
    }

    public MessageException(ExceptionEnums exceptionEnums) {
        super(exceptionEnums.getMessage());
        this.code = exceptionEnums.getCode();
    }


    public MessageException(ExceptionEnums exceptionEnums , String message) {
        super(message);
        this.code = exceptionEnums.getCode();
    }

    public int getCode(){
        return code;
    }
}
