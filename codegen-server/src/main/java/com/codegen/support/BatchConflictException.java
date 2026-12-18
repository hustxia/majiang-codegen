package com.codegen.support;

/** 只允许重试的冲突异常：唯一键 / 乐观锁 0 行 */
public class BatchConflictException extends RuntimeException {
    public BatchConflictException(String message) {
        super(message);
    }
}
