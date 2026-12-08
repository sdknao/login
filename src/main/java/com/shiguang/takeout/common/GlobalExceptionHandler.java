package com.shiguang.takeout.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理
 *
 * 四类异常在这里被「翻译」成统一的 Result，并带上对应的状态码：
 *   1. BusinessException        —— 业务规则不满足，按异常自带的 code 返回
 *                                  （密码错误 = 4001，其余业务失败 = 4000）
 *   2. 参数校验异常              —— @Valid 不通过（空用户名、字段为空）= 400
 *   3. DuplicateKeyException    —— 数据库唯一索引冲突（并发注册同一手机号）= 4000
 *   4. 其他未预料异常            —— 兜底 = 500
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 业务异常：按异常自带的 code 返回（密码错误 4001、其余 4000） */
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusiness(BusinessException e) {
        log.warn("业务异常[{}]: {}", e.getCode(), e.getMessage());
        return Result.error(e.getCode(), e.getMessage());
    }

    /** 参数校验失败：空用户名 / 空密码等，统一返回 400 */
    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public Result<Void> handleValid(Exception e) {
        String msg = "参数校验失败";
        if (e instanceof MethodArgumentNotValidException ex && ex.getBindingResult().getFieldError() != null) {
            msg = ex.getBindingResult().getFieldError().getDefaultMessage();
        } else if (e instanceof BindException ex && ex.getFieldError() != null) {
            msg = ex.getFieldError().getDefaultMessage();
        }
        return Result.error(ResultCode.PARAM_ERROR, msg);
    }

    /** 唯一索引冲突：并发注册同一手机号时，第二条 insert 会走到这里 */
    @ExceptionHandler(DuplicateKeyException.class)
    public Result<Void> handleDuplicate(DuplicateKeyException e) {
        log.warn("唯一约束冲突: {}", e.getMessage());
        return Result.error(ResultCode.BUSINESS_ERROR, "该手机号已注册，请直接登录");
    }

    /** 兜底：任何没预料到的异常，返回 500 */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleOther(Exception e) {
        log.error("系统异常", e);
        return Result.error(ResultCode.SERVER_ERROR, "服务器开小差了：" + e.getMessage());
    }
}
