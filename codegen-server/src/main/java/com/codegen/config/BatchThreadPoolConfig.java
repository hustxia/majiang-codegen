package com.codegen.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** V9.33 批量执行专用线程池：与业务请求池隔离，队列满由调用方线程执行（CallerRunsPolicy） */
@Configuration
public class BatchThreadPoolConfig {

    @Bean("batchThreadPoolExecutor")
    public ThreadPoolExecutor batchThreadPoolExecutor(BatchProperties props) {
        BatchProperties.Concurrency c = props.getConcurrency();
        return new ThreadPoolExecutor(
                c.getCorePoolSize(),
                c.getMaxPoolSize(),
                60L, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(c.getQueueCapacity()),
                new ThreadPoolExecutor.CallerRunsPolicy());
    }
}
