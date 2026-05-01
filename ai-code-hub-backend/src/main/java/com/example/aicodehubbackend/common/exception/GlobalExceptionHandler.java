package com.example.aicodehubbackend.common.exception;

import com.example.aicodehubbackend.common.result.Result;
import com.example.aicodehubbackend.common.result.ResultCode;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import javax.servlet.http.HttpServletRequest;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException exception) {
        return new Result<>(exception.getCode(), exception.getMessage(), null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleMethodArgumentNotValidException(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldError() == null
                ? ResultCode.BAD_REQUEST.getMessage()
                : exception.getBindingResult().getFieldError().getDefaultMessage();
        return Result.failed(ResultCode.BAD_REQUEST, message);
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception exception, HttpServletRequest request) {
        return Result.failed(ResultCode.INTERNAL_SERVER_ERROR,
                request.getRequestURI() + ": " + exception.getMessage());
    }
}
