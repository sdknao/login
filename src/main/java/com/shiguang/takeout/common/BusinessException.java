package com.shiguang.takeout.common;

/**
 * 业务异常
 *
 * 用法：service 层发现业务规则不满足时，直接 throw new BusinessException(...)。
 * 不用写 try-catch —— 由 GlobalExceptionHandler 统一捕获并转成 Result。
 *
 * 带 code 字段是为了让「密码错误」这类特定场景能返回专属状态码 4001，
 * 而不是所有业务失败都挤在同一个码上。
 */
public class BusinessException extends RuntimeException {

    /** 默认通用业务失败码 */
    private final Integer code;

    public BusinessException(String message) {
        super(message);
        this.code = ResultCode.BUSINESS_ERROR.getCode();
    }

    /** 指定状态码，如密码错误用 ResultCode.PASSWORD_ERROR */
    public BusinessException(ResultCode rc, String message) {
        super(message);
        this.code = rc.getCode();
    }

    public Integer getCode() {
        return code;
    }
}
