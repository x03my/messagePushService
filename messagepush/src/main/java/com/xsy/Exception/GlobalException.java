package com.xsy.Exception;


import com.xsy.enums.ExceptionEnums;
import com.xsy.model.Result.ResponseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;


/*


 */
@RestControllerAdvice
@Slf4j
public class GlobalException {

    // 捕获自定义异常
    @ExceptionHandler(MessageException.class)
    public ResponseResult BusinessExceptionHandler(MessageException e){
        log.error("MessageException",e);
        return ResponseResult.failBusinessException(e.getCode() ,e.getMessage() );
    }

    // 捕获运行时异常
    @ExceptionHandler(RuntimeException.class)
    public ResponseResult  RunTimeExceptionHandler(RuntimeException e , ExceptionEnums enums){
        log.error("RuntimeException",e);
        return ResponseResult.fail(enums.getCode() , e.getMessage());
    }



}
