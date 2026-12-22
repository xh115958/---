package com.campus.dish.common;

/**
 * 统一业务状态码，与 docs/02-接口清单.md 保持一致。
 */
public final class ResultCode {

    public static final int SUCCESS = 200;
    public static final int BAD_REQUEST = 400;
    public static final int UNAUTHORIZED = 401;
    public static final int FORBIDDEN = 403;
    public static final int NOT_FOUND = 404;
    public static final int METHOD_NOT_ALLOWED = 405;
    public static final int CONFLICT = 409;
    public static final int SERVER_ERROR = 500;

    private ResultCode() {
    }
}