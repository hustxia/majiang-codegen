package com.codegen.support;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 批号生成：时间戳（可读性）+ 4 位序号 + UUID 尾段（唯一性）。
 *
 * <p>坑库 mysql.md 判据：yyyyMMddHHmmss 一秒只能容纳一个号，批量导入/重试补偿必须追加序号或 UUID；
 * 唯一性绝不依赖时间戳本身。
 */
public final class BatchNoGenerator {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final AtomicInteger SEQ = new AtomicInteger();

    private BatchNoGenerator() {
    }

    public static String next() {
        String tail = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return "B" + LocalDateTime.now().format(FMT)
                + String.format("%04d", SEQ.incrementAndGet() % 10000) + tail;
    }
}
