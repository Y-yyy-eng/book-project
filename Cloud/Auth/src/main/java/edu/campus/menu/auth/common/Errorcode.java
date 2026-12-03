package edu.campus.menu.auth.common;

import lombok.Getter;

@Getter
public enum Errorcode
{
    PARAM_INVALID(400,   "参数不合法"),
    CAPTCHA_INVALID(4001,"验证码错误或已过期"),
    PASSWORD_MISMATCH(4002,"两次输入的密码不一致"),
    RATE_LIMITED(4290,   "操作过于频繁，请稍后再试"),
    BAD_CREDENTIALS(4010,"账号或密码错误"),
    ACCOUNT_LOCKED(4011, "账号已被锁定，请稍后再试"),
    ACCOUNT_DISABLED(4012,"账号已被禁用"),
    TOKEN_INVALID(4013,  "登录状态无效，请重新登录"),
    TOKEN_REUSED(4014,   "登录凭证已失效，请重新登录"),
    TOKEN_EXPIRED(4016,  "登录状态已过期，请重新登录"),
    USER_EXISTS(4090,    "该账号已被注册"),
    EMAIL_EXISTS(4091,   "该邮箱已被注册"),
    UNAUTHORIZED(4015, "未授权访问，请先登录"),
    FORBIDDEN(4030, "无权限执行该操作"),
    SELF_OPERATION_FORBIDDEN(4031, "不能对当前登录账号执行该操作"),
    LAST_ADMIN_FORBIDDEN(4032, "系统至少需要保留一名管理员"),
    USER_NOT_FOUND(4042, "用户不存在"),
    SYSTEM_ERROR(5000,   "系统繁忙，请稍后再试");


    private final int code;
    private final String msg;
    Errorcode(int code,String msg){this.code=code;this.msg=msg;}
}