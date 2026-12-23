package com.smile.joyhomeserver.common;

/**
 * Authorization 请求头解析。
 */
public final class AuthHeader {

    private static final String BEARER_PREFIX = "Bearer ";

    private AuthHeader() {
    }

    /**
     * 从 Authorization 头中取出 Bearer token，缺失或格式错误时抛出 401 业务异常。
     */
    public static String extractBearer(String authorization) {
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            throw new BusinessException(401, "未登录或 token 缺失");
        }
        String token = authorization.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            throw new BusinessException(401, "未登录或 token 缺失");
        }
        return token;
    }
}
