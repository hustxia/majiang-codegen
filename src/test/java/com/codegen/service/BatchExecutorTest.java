package com.codegen.service;

import com.codegen.config.BatchProperties;
import com.codegen.dto.BatchCommand;
import com.codegen.dto.BatchRowDTO;
import com.codegen.entity.GenBatchJob;
import com.codegen.mapper.GenBatchItemMapper;
import com.codegen.mapper.GenBatchJobMapper;
import com.codegen.support.BatchConflictException;
import com.codegen.support.BatchSupport;
import com.codegen.support.BatchNoGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** 执行器：分片 / 失败隔离 / 冲突重试 / 全回滚，均不依赖真实数据库 */
class BatchExecutorTest {

    private BatchExecutor executor;
    private GenBatchJobMapper jobMapper;
    private GenBatchItemMapper itemMapper;
    private FakeSupport support;

    @BeforeEach
    void setUp() {
        jobMapper = org.mockito.Mockito.mock(GenBatchJobMapper.class);
        itemMapper = org.mockito.Mockito.mock(GenBatchItemMapper.class);
        support = new FakeSupport();
        BatchProperties props = new BatchProperties();
        props.setShardSize(2);
        props.setConcurrencyThreshold(2);
        props.getRetry().setBackoffMs(1);
        ThreadPoolExecutor pool = new ThreadPoolExecutor(2, 4, 30, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(100), new ThreadPoolExecutor.CallerRunsPolicy());
        executor = new BatchExecutor(pool, new FakeTm(), jobMapper, itemMapper, props, List.of(support));
    }

    private BatchCommand cmd(String mode, String... names) {
        List<BatchRowDTO> rows = new ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            BatchRowDTO row = new BatchRowDTO();
            row.setRowNo(i + 1);
            row.setFields(Map.of("tableName", names[i]));
            rows.add(row);
        }
        BatchCommand cmd = new BatchCommand();
        cmd.setBizType("test");
        cmd.setOperation("CREATE");
        cmd.setMode(mode);
        cmd.setBatchNo(BatchNoGenerator.next());
        cmd.setRows(rows);
        return cmd;
    }

    @Test
    void 全成功批次状态为SUCCESS() {
        GenBatchJob job = executor.execute(cmd(GenBatchJob.MODE_SHARD, "a", "b", "c"));
        assertEquals(GenBatchJob.STATUS_SUCCESS, job.getStatus());
        assertEquals(3, job.getOkRows());
        assertEquals(0, job.getFailRows());
        assertEquals(2, job.getTotalShards());
    }

    @Test
    void 单行唯一键冲突只进失败明细其余成功() {
        GenBatchJob job = executor.execute(cmd(GenBatchJob.MODE_SHARD, "a", "dup", "c"));
        assertEquals(GenBatchJob.STATUS_PARTIAL, job.getStatus());
        assertEquals(2, job.getOkRows());
        assertEquals(1, job.getFailRows());
    }

    @Test
    void 乐观锁冲突重试三次后成功() {
        GenBatchJob job = executor.execute(cmd(GenBatchJob.MODE_SHARD, "flaky", "b"));
        assertEquals(GenBatchJob.STATUS_SUCCESS, job.getStatus());
        assertEquals(3, support.flakyAttempts); // 前两次冲突 + 第 3 次成功
    }

    @Test
    void 全部或全不模式失败整批回滚() {
        GenBatchJob job = executor.execute(cmd(GenBatchJob.MODE_ALL, "dup", "b"));
        assertEquals(GenBatchJob.STATUS_FAILED, job.getStatus());
        assertEquals(1, job.getFailRows());
    }

    @Test
    void 多线程分片共享进度计数不丢片() {
        GenBatchJob job = executor.execute(cmd(GenBatchJob.MODE_SHARD,
                "a", "b", "c", "d", "e", "f", "g"));
        assertEquals(GenBatchJob.STATUS_SUCCESS, job.getStatus());
        assertEquals(7, job.getOkRows());
        assertEquals(4, job.getDoneShards());
    }

    /** 测试用事务管理器：不连库，只提供事务边界 */
    static class FakeTm extends AbstractPlatformTransactionManager {
        @Override protected Object doGetTransaction() { return new Object(); }
        @Override protected void doBegin(Object transaction, TransactionDefinition definition) { }
        @Override protected void doCommit(DefaultTransactionStatus status) { }
        @Override protected void doRollback(DefaultTransactionStatus status) { }
    }

    /** dup=唯一键冲突；flaky=前两次乐观锁冲突后成功 */
    static class FakeSupport implements BatchSupport<Object> {
        int flakyAttempts = 0;

        @Override public String bizType() { return "test"; }

        @Override
        public Object insert(Map<String, Object> fields) {
            String name = String.valueOf(fields.getOrDefault("tableName", ""));
            if ("dup".equals(name)) {
                throw new DuplicateKeyException("唯一键冲突：table_name=" + name);
            }
            if ("flaky".equals(name) && flakyAttempts++ < 2) {
                throw new BatchConflictException("乐观锁冲突");
            }
            return UUID.randomUUID().toString();
        }

        @Override public String update(String id, Map<String, Object> fields) { return id; }
        @Override public void delete(String id) { }
        @Override public String summarize(Map<String, Object> fields) { return String.valueOf(fields); }
    }
}
