package com.shiguang.takeout.common;

import lombok.Data;

import java.io.Serializable;

/**
 * 统一响应结果
 *
 * 状态码统一取 {@link ResultCode} 枚举，不再各处写魔法数字：
 *   code = 200   成功
 *   code = 400   参数错误（如空用户名）
 *   code = 401   未登录 / 登录已失效，前端据此跳回登录页
 *   code = 4001  账号或密码错误
 *   code = 500   服务器内部错误
 *
 * 为什么要统一？前端只需要判断 code，不用为每个接口写一套错误处理。
 */
@Data
public class Result<T> implements Serializable {

    private Integer code;
    private String msg;
    private T data;

    public static <T> Result<T> success() {
        return success(ResultCode.SUCCESS.getMsg(), null);
    }

    public static <T> Result<T> success(T data) {
        return success(ResultCode.SUCCESS.getMsg(), data);
    }

    public static <T> Result<T> success(String msg, T data) {
        Result<T> r = new Result<>();
        r.code = ResultCode.SUCCESS.getCode();
        r.msg = msg;
        r.data = data;
        return r;
    }

    /** 通用业务失败，默认用 4000 */
    public static <T> Result<T> error(String msg) {
        return error(ResultCode.BUSINESS_ERROR.getCode(), msg);
    }

    /** 用枚举里的码和默认消息 */
    public static <T> Result<T> error(ResultCode rc) {
        return error(rc.getCode(), rc.getMsg());
    }

    /** 用枚举里的码 + 自定义消息 */
    public static <T> Result<T> error(ResultCode rc, String msg) {
        return error(rc.getCode(), msg);
    }

    /** 完全自定义码和消息（兼容旧调用，如拦截器的 401） */
    public static <T> Result<T> error(Integer code, String msg) {
        Result<T> r = new Result<>();
        r.code = code;
        r.msg = msg;
        return r;
    }
}
