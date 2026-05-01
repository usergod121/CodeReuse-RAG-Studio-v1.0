package com.example.aicodehubbackend.common.result;

public enum ResultCode {

    SUCCESS(0, "success"),
    BAD_REQUEST(40001, "invalid parameter"),
    UNAUTHORIZED(40100, "unauthorized"),
    FORBIDDEN(40300, "forbidden"),
    NOT_FOUND(40400, "not found"),
    USERNAME_EXISTS(41001, "username already exists"),
    EMAIL_EXISTS(41002, "email already exists"),
    USER_DISABLED(41003, "user disabled"),
    ACCOUNT_OR_PASSWORD_ERROR(41004, "username/email or password incorrect"),
    INTERNAL_SERVER_ERROR(50000, "internal server error");

    private final Integer code;
    private final String message;

    ResultCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

    public Integer getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
