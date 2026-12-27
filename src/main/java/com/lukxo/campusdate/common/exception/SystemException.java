package com.lukxo.campusdate.common.exception;

/** 技术边界故障：保留内部上下文和原始原因，统一处理器不会将其原文返回客户端。 */
public class SystemException extends RuntimeException {

    public SystemException(String message, Throwable cause) {
        super(message, cause);
    }
}
