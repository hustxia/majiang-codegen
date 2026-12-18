package com.codegen.service;

import com.codegen.config.BatchProperties;
import com.codegen.dto.BatchCommand;
import com.codegen.dto.BatchRowDTO;
import com.codegen.entity.GenBatchItem;
import com.codegen.entity.GenBatchJob;
import com.codegen.mapper.GenBatchItemMapper;
import com.codegen.mapper.GenBatchJobMapper;
import com.codegen.support.BatchConflictException;
import com.codegen.support.BatchSupport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * V9.33 批量执行器：分片 + 线程池隔离 + 全局信号量 + 分片级事务 + 失败隔离 + 冲突重试。
 *
 * <p>一个分片 = 一个短事务；单片内单行失败被捕获成失败明细，不影响同片其他行。
 * 热点行按 id 哈希分到同一片，从源头消掉同 id 的乐观锁互撞。
 */
@Slf4j
@Component
public class BatchExecutor {

    private final ThreadPoolExecutor pool;
    private final TransactionTemplate tx;
    private final Semaphore semaphore;
    private final GenBatchJobMapper jobMapper;
    private final GenBatchItemMapper itemMapper;
    private final BatchProperties props;
    private final Map<String, BatchSupport<?>> supports = new HashMap<>();

    @SuppressWarnings("unchecked")
    public BatchExecutor(@Qualifier("batchThreadPoolExecutor") ThreadPoolExecutor pool,
                         PlatformTransactionManager tm,
                         GenBatchJobMapper jobMapper,
                         GenBatchItemMapper itemMapper,
                         BatchProperties props,
                         List<BatchSupport<?>> supportList) {
        this.pool = pool;
        this.tx = new TransactionTemplate(tm);
        this.jobMapper = jobMapper;
        this.itemMapper = itemMapper;
        this.props = props;
        this.semaphore = new Semaphore(props.getConcurrency().getMaxParallelBatches());
        supportList.forEach(s -> supports.put(s.bizType(), s));
    }

    /** 同步执行（接口返回时批次已终态；进度接口仍可观察异步场景的中间态） */
    public GenBatchJob execute(BatchCommand cmd) {
        List<BatchRowDTO> rows = cmd.getRows();
        if (rows == null || rows.isEmpty()) {
            throw new IllegalArgumentException("批量行不能为空");
        }
        if (rows.size() > props.getMaxRows()) {
            throw new IllegalArgumentException("单批最多 " + props.getMaxRows() + " 行，当前 " + rows.size());
        }
        BatchSupport<?> support = supports.get(cmd.getBizType());
        if (support == null) {
            throw new IllegalArgumentException("未注册的批量业务类型：" + cmd.getBizType());
        }

        GenBatchJob job = new GenBatchJob();
        job.setBatchNo(cmd.getBatchNo());
        job.setBizType(cmd.getBizType());
        job.setOperation(cmd.getOperation());
        job.setMode(cmd.getMode());
        job.setStatus(GenBatchJob.STATUS_RUNNING);
        job.setTotalRows(rows.size());
        job.setTotalShards(0);
        job.setDoneShards(0);
        job.setOkRows(0);
        job.setFailRows(0);
        job.setRequestBy(cmd.getRequestBy());
        job.setStartTime(LocalDateTime.now());
        jobMapper.insert(job);

        List<List<BatchRowDTO>> shards = shard(cmd.getOperation(), rows);
        job.setTotalShards(shards.size());
        jobMapper.updateById(job);

        AtomicInteger ok = new AtomicInteger();
        AtomicInteger fail = new AtomicInteger();
        boolean multi = rows.size() > props.getConcurrencyThreshold();
        if (multi) {
            CountDownLatch latch = new CountDownLatch(shards.size());
            for (List<BatchRowDTO> shard : shards) {
                CompletableFuture.runAsync(() -> runShard(job, support, cmd, shard, ok, fail), pool)
                        .whenComplete((v, e) -> latch.countDown());
            }
            try {
                latch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("批量执行被中断", e);
            }
        } else {
            for (List<BatchRowDTO> shard : shards) {
                runShard(job, support, cmd, shard, ok, fail);
            }
        }

        job.setOkRows(ok.get());
        job.setFailRows(fail.get());
        job.setDoneShards(shards.size());
        job.setEndTime(LocalDateTime.now());
        job.setStatus(fail.get() == 0 ? GenBatchJob.STATUS_SUCCESS : GenBatchJob.STATUS_PARTIAL);
        if (fail.get() > 0) {
            job.setFailSummary(fail.get() + " 行失败，明细见 /gen/batch/items/page");
        }
        if (GenBatchJob.MODE_ALL.equals(cmd.getMode()) && fail.get() > 0) {
            job.setStatus(GenBatchJob.STATUS_FAILED);
        }
        jobMapper.updateById(job);
        return job;
    }

    private void runShard(GenBatchJob job, BatchSupport<?> support, BatchCommand cmd,
                          List<BatchRowDTO> shard, AtomicInteger ok, AtomicInteger fail) {
        boolean acquired = false;
        try {
            semaphore.acquire();
            acquired = true;
            if (GenBatchJob.MODE_ALL.equals(cmd.getMode())) {
                // ALL_OR_NOTHING：整批单事务，任一失败抛异常回滚；失败明细在事务外补记一条摘要
                try {
                    tx.executeWithoutResult(s -> {
                        for (BatchRowDTO row : shard) {
                            String resultId = apply(support, cmd, row);
                            // apply 内部异常直接抛出，由 TransactionTemplate 回滚整片
                            ok.incrementAndGet();
                            log.trace("row {} -> {}", row.getRowNo(), resultId);
                        }
                    });
                } catch (RuntimeException e) {
                    fail.incrementAndGet();
                    GenBatchItem item = new GenBatchItem();
                    item.setBatchNo(job.getBatchNo());
                    item.setRowNo(1);
                    item.setOperation(cmd.getOperation());
                    item.setStatus(GenBatchItem.STATUS_FAILED);
                    item.setFailReason("ALL_OR_NOTHING 整批回滚：" + truncate(e.getMessage()));
                    itemMapper.insert(item);
                    log.warn("批次 {} 全回滚：{}", job.getBatchNo(), e.getMessage());
                }
            } else {
                tx.executeWithoutResult(s -> {
                    for (BatchRowDTO row : shard) {
                        processRow(job, support, cmd, row, ok, fail);
                    }
                });
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            if (acquired) {
                semaphore.release();
            }
            // 多线程分片共享同一个 job 对象：自增与写回必须原子，否则 doneShards 会互相覆盖
            synchronized (job) {
                job.setDoneShards(job.getDoneShards() + 1);
                jobMapper.updateById(job);
            }
        }
    }

    /** @return 失败原因；成功返回 null */
    private String processRow(GenBatchJob job, BatchSupport<?> support, BatchCommand cmd,
                              BatchRowDTO row, AtomicInteger ok, AtomicInteger fail) {
        String failReason = null;
        String resultId = null;
        try {
            resultId = withRetry(() -> apply(support, cmd, row));
            ok.incrementAndGet();
        } catch (Exception e) {
            failReason = truncate(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
            fail.incrementAndGet();
        }
        GenBatchItem item = new GenBatchItem();
        item.setBatchNo(job.getBatchNo());
        item.setRowNo(row.getRowNo() == null ? 0 : row.getRowNo());
        item.setBizId(row.getId());
        item.setOperation(cmd.getOperation());
        item.setStatus(failReason == null ? GenBatchItem.STATUS_SUCCESS : GenBatchItem.STATUS_FAILED);
        item.setFailReason(failReason);
        item.setRawJson(truncate(support.summarize(row.getFields())));
        item.setResultId(resultId);
        itemMapper.insert(item);
        return failReason;
    }

    @SuppressWarnings("unchecked")
    private <T> String apply(BatchSupport<T> support, BatchCommand cmd, BatchRowDTO row) {
        Map<String, Object> fields = row.getFields() == null ? Map.of() : row.getFields();
        return switch (cmd.getOperation()) {
            case "CREATE" -> {
                Object id = support.insert(fields);
                yield id == null ? null : String.valueOf(id);
            }
            case "UPDATE" -> support.update(row.getId(), fields);
            case "DELETE" -> {
                support.delete(row.getId());
                yield row.getId();
            }
            default -> throw new IllegalArgumentException("不支持的批量操作：" + cmd.getOperation());
        };
    }

    /** 只重试唯一键 / 乐观锁冲突，50/100/200ms 指数回退 */
    private String withRetry(java.util.function.Supplier<String> action) {
        int attempts = props.getRetry().getMaxAttempts();
        long backoff = props.getRetry().getBackoffMs();
        for (int i = 1; i <= attempts; i++) {
            try {
                return action.get();
            } catch (DuplicateKeyException | BatchConflictException e) {
                if (i == attempts) {
                    throw e;
                }
                try {
                    Thread.sleep(backoff * (1L << (i - 1)));
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
            }
        }
        return null;
    }

    /** 更新/删除按 id 哈希分桶（同 id 串行），其余按行号顺序分片 */
    private List<List<BatchRowDTO>> shard(String operation, List<BatchRowDTO> rows) {
        int size = Math.max(1, props.getShardSize());
        Map<Integer, List<BatchRowDTO>> buckets = new LinkedHashMap<>();
        if (("UPDATE".equals(operation) || "DELETE".equals(operation)) && rows.stream().anyMatch(r -> r.getId() != null)) {
            for (BatchRowDTO row : rows) {
                int key = row.getId() == null ? 0 : Math.abs(row.getId().hashCode() % size);
                buckets.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
            }
        } else {
            for (int i = 0; i < rows.size(); i++) {
                buckets.computeIfAbsent(i / size, k -> new ArrayList<>()).add(rows.get(i));
            }
        }
        return new ArrayList<>(buckets.values());
    }

    private static String truncate(String s) {
        if (s == null) {
            return "";
        }
        return s.length() > 480 ? s.substring(0, 480) : s;
    }
}
