package com.shiguang.takeout.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 统一响应状态码枚举
 *
 * 全项目只用这里的码，避免各处魔法数字：
 *   200   成功
 *   400   参数错误（空用户名、格式不对等）
 *   401   未登录 / 登录已失效，前端据此跳回登录页
 *   4000  通用业务失败
 *   4001  账号或密码错误 —— 登录接口的专属错误码
 *   500   服务器内部错误
 */
@Getter
@AllArgsConstructor
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    PARAM_ERROR(400, "参数错误"),
    NOT_LOGIN(401, "登录已失效，请重新登录"),
    BUSINESS_ERROR(4000, "业务处理失败"),
    PASSWORD_ERROR(4001, "账号或密码错误"),
    SERVER_ERROR(500, "服务器内部错误");

    private final Integer code;
    private final String msg;
}
