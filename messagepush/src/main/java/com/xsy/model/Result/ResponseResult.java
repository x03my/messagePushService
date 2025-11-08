package com.xsy.model.Result;


import lombok.Data;

@Data
public class ResponseResult<T> {

    private int code;
    private String message;
    private T data;

    private ResponseResult(int code,String message,T data){
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static <T> ResponseResult success(T data){
        return new ResponseResult(200,"success",data);
    }

    public static <T> ResponseResult success(int code ,T data){
        return new ResponseResult(code,"success",data);
    }


    public static ResponseResult error(){
        return new ResponseResult(500,"error",null);
    }
    public static <T> ResponseResult error(int code , T object){
        return new ResponseResult(500,"error",object);
    }

    public static <T> ResponseResult<T> failBusinessException(int code , String message){
        return new ResponseResult(code, message, null);
    }

    public static <T> ResponseResult<T> fail(int code , String message){
        return new ResponseResult(code, message, null);
    }
}
