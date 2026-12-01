# 批量写库不翻车：限流、线程池隔离、信号量、CAS 四层设防（Spring Boot 3 实战）

> **代码仓库**：Gitee https://gitee.com/hustxiayuhong/CodeGen ｜ GitHub https://github.com/hustxia/majiang-codegen （觉得有用请点个 Star ⭐）
> **在线演示**：https://hustxia.github.io/majiang-codegen/ （浏览器直接看真实生成效果，无需安装任何东西）

CSDN 热榜上"并发""批量""数据库"从来不是新鲜词，但真到生产里，**批量写操作翻车的姿势每年都在翻新**：一个 for 循环里 `updateById` 打挂连接池、批量接口被人拿脚本连点打爆线程池、两个用户同时改同一行互相覆盖……

我在开源项目「码匠 CodeGen」里做 V9.33 数据批量操作能力包时，把常见的坑一次性设防成了**四层**：滑动窗口限流 → 线程池隔离 → 全局信号量 → 行级 CAS。这篇按"每一层防什么、怎么实现、翻车现场"展开，代码全部来自真实提交（`BatchExecutor.java` / `SlidingWindowLimiter.java`），693 项单测全绿。

先看整体结构：

![批量操作看板实机截图](V9.33-批量操作看板-实机验证.png)

四层防线各守一道门：

| 层 | 防什么 | 实现位置 | 超限行为 |
|---|---|---|---|
| 1. 滑动窗口限流 | 接口被脚本连点、恶意刷批 | `SlidingWindowLimiter` | 直接拒绝，不进线程池 |
| 2. 线程池隔离 | 批量任务吃光 Tomcat 工作线程 | 独立 `batchThreadPoolExecutor` + `CallerRunsPolicy` | 调用线程自己跑，不拒绝 |
| 3. 全局信号量 | 同时在库上跑的批次过多 | `Semaphore(maxParallelBatches)` | 排队等令牌 |
| 4. 行级 CAS | 并发修改同一行互相覆盖 | `update_time` 条件更新 | 冲突重试，50/100/200ms 回退 |

## 一、第一层：滑动窗口限流，超限不进线程池

限流是唯一"应该失败得越早越好"的层——请求还没到业务逻辑就该被挡掉。单实例场景不用引 Sentinel / Resilience4j，40 行够了：

```java
/** 轻量滑动窗口计数器：单实例限流，超限不进线程池 */
public class SlidingWindowLimiter {

    private final Map<String, Deque<Long>> windows = new ConcurrentHashMap<>();

    /** @return true=允许；false=超限 */
    public boolean tryAcquire(String key, int max, long windowMs) {
        long now = Instant.now().toEpochMilli();
        Deque<Long> q = windows.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (q) {
            // 滑出窗口外的旧记录
            while (!q.isEmpty() && now - q.peekFirst() >= windowMs) {
                q.pollFirst();
            }
            if (q.size() >= max) return false;
            q.addLast(now);
            return true;
        }
    }
}
```

**按用户 + 业务类型做 key**（比如 `batch:gen_table:1001`），普通用户 60 秒 10 批，没人受影响；脚本连点第二秒就被拒。`synchronized` 只锁单个 key 的队列，不同用户互不阻塞——单实例限流，够用就好。

## 二、第二层：线程池隔离，拒绝策略选 CallerRunsPolicy

批量执行绝不能和 Web 请求共用线程资源。独立的池 + 一个关键参数：

```java
@Bean("batchThreadPoolExecutor")
public ThreadPoolExecutor batchThreadPoolExecutor(BatchProperties props) {
    return new ThreadPoolExecutor(
            props.getConcurrency().getCoreThreads(),
            props.getConcurrency().getMaxThreads(),
            60, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(props.getConcurrency().getQueueSize()),
            // 队列满时由提交线程自己执行：不丢任务，天然降速
            new ThreadPoolExecutor.CallerRunsPolicy());
}
```

**为什么是 `CallerRunsPolicy` 而不是默认的 `AbortPolicy`？** 批量任务的语义是"用户要这批数据改完"，直接抛 `RejectedExecutionException` 等于丢用户数据。`CallerRunsPolicy` 让提交线程自己跑分片——看似"变慢"，实际是最优雅的背压：**系统过载时吞吐自动降到 1 个线程的速率，任务一个不丢**。批量场景这个特性价值极大。

池里执行的分片逻辑：

```java
boolean multi = rows.size() > props.getConcurrencyThreshold();
if (multi) {
    CountDownLatch latch = new CountDownLatch(shards.size());
    for (List<BatchRowDTO> shard : shards) {
        CompletableFuture.runAsync(() -> runShard(job, support, cmd, shard, ok, fail), pool)
                .whenComplete((v, e) -> latch.countDown());
    }
    latch.await();
} else {
    for (List<BatchRowDTO> shard : shards) {
        runShard(job, support, cmd, shard, ok, fail);
    }
}
```

小批量（低于阈值）直接同步循环，**不装并发**——线程池切换的成本比串行还高。阈值默认值放配置里，不同库不同表可调。

## 三、第三层：全局信号量，控制真正打到库上的并发

线程池限的是"同时执行的批量任务"，但每个任务内部还有分片并发。真正决定数据库压力的是**同时在跑的行级操作总数**，用信号量在分片入口统一控：

```java
private void runShard(GenBatchJob job, BatchSupport<?> support, BatchCommand cmd,
                      List<BatchRowDTO> shard, AtomicInteger ok, AtomicInteger fail) {
    boolean acquired = false;
    try {
        semaphore.acquire();          // 全局令牌：同时打到库上的分片数有硬上限
        acquired = true;
        tx.executeWithoutResult(s -> { // 一个分片 = 一个短事务
            for (BatchRowDTO row : shard) {
                processRow(job, support, cmd, row, ok, fail);
            }
        });
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    } finally {
        if (acquired) semaphore.release();
        // 多线程分片共享同一个 job 对象：自增与写回必须原子，否则 doneShards 会互相覆盖
        synchronized (job) {
            job.setDoneShards(job.getDoneShards() + 1);
            jobMapper.updateById(job);
        }
    }
}
```

两个容易漏的细节：

1. **一个分片 = 一个短事务**。不要整批一个大事务——500 行一个事务，回滚代价大、锁持有时间长、还容易超 `max_allowed_packet`。分片级事务让失败粒度可控。
2. **进度计数要 `synchronized (job)`**。注释里写的就是翻车实录：多线程分片共享同一个 job 对象，`setDoneShards(get+1)` 不是原子的，进度会互相覆盖——这个 bug 只在高并发分片下偶现，压测才暴露。

## 四、第四层：行级 CAS——以及为什么我们没用 @Version

乐观锁最顺手的写法是 MyBatis-Plus 的 `@Version` 注解，我们最终**放弃**了它，原因值得单独讲：

**翻车现场**：给共享实体 `GenTable` 加 `@Version` 后，15 项契约测试立刻变红——H2 测试库的建表脚本没有 `version` 列，而 `@Version` 会强制在 UPDATE 语句里带上这一列。共享实体牵一发而动全身，为了批量功能改全库建表脚本，风险不成比例。

**替代方案：用已有的 `update_time` 做 CAS**：

```java
LambdaUpdateWrapper<GenTable> w = new LambdaUpdateWrapper<GenTable>()
        .eq(GenTable::getId, exist.getId())
        .eq(GenTable::getDeleted, 0)
        .eq(GenTable::getUpdateTime, exist.getUpdateTime());  // 版本号就是 update_time
GenTable carrier = new GenTable();
carrier.setProjectId(exist.getProjectId());  // 防 FieldStrategy.IGNORED 写 null
mapper.update(carrier, w);
```

更新影响行数为 0 就说明中间有人改过 → 抛 `BatchConflictException` → 进入重试。**不新增列、不动共享实体、语义完全等价**——如果你库里每张表本来就有 `update_time`，这就是免费的乐观锁。

**但上面这段代码里还藏着一个更毒的坑**。`carrier` 为什么要把 `projectId` 塞回去？因为实体字段上标了 `@TableField(updateStrategy = FieldStrategy.IGNORED)`（为了支持"显式置空"的场景），`mapper.update(new GenTable(), w)` 会把所有非 null 之外的策略字段也写进 SET 子句——结果就是把 `project_id` 更新成了 null。**`IGNORED` 策略下，"只填要改的字段的载体对象"是必须遵守的纪律**，注释里必须写明，否则下一个人改代码就踩回去了。

## 五、冲突重试：只重试该重试的异常

```java
/** 只重试唯一键 / 乐观锁冲突，50/100/200ms 指数回退 */
private String withRetry(java.util.function.Supplier<String> action) {
    int attempts = props.getRetry().getMaxAttempts();
    long backoff = props.getRetry().getBackoffMs();
    for (int i = 1; i <= attempts; i++) {
        try {
            return action.get();
        } catch (DuplicateKeyException | BatchConflictException e) {
            if (i == attempts) throw e;
            Thread.sleep(backoff * (1L << (i - 1)));  // 50 → 100 → 200ms
        }
    }
    return null;
}
```

重试白名单**只放**唯一键冲突和乐观锁冲突。NPE、参数校验失败这些重试一万次还是失败，盲目重试只会放大故障。指数回退 50ms 起，三次封顶——批量的重试预算要克制，单行失败就进失败明细，别让一行拖死整批。

## 六、失败隔离与分片哈希：同一行别撞到两个线程

最后两块拼图：

**1. 失败明细隔离**。单行失败不抛出、不回滚同片其他行，而是落 `gen_batch_item` 失败明细（行号、原因、原始数据摘要），批次终态标 `PARTIAL`。前端看板上失败行可以单独查看原因、单独重跑——**批量功能的用户体验，一半在失败明细的呈现上**。

**2. 热点行按 id 哈希分桶**：

```java
/** 更新/删除按 id 哈希分桶（同 id 串行），其余按行号顺序分片 */
private List<List<BatchRowDTO>> shard(String operation, List<BatchRowDTO> rows) {
    int size = Math.max(1, props.getShardSize());
    Map<Integer, List<BatchRowDTO>> buckets = new LinkedHashMap<>();
    if (("UPDATE".equals(operation) || "DELETE".equals(operation)) && ...) {
        for (BatchRowDTO row : rows) {
            int key = Math.abs(row.getId().hashCode() % size);
            buckets.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
        }
    }
    ...
}
```

这是从源头消掉乐观锁互撞：如果两次分片都含 id=100 的行，两个线程会同时 CAS 同一行，一个必撞。**按 id 哈希保证同一行永远落在同一片，片内串行，冲突率直接归零**——比分片后靠重试兜底便宜得多。

## 结语：四层各司其职，一层都不能省

复盘一下这套设防的逻辑链：

- 没有限流 → 接口被脚本打爆，后面三层全在处理垃圾流量；
- 没有池隔离 → 批量任务拖死 Web 请求，平台整体不可用；
- 没有信号量 → 并发分片打挂数据库连接池；
- 没有 CAS → 用户 A 的修改被用户 B 无声覆盖，数据静默损坏。

**前两层保护系统，后两层保护数据**。任何一层省掉，故障形态不同但结局一样。这套设计已作为生成模板（`batchSupport.ftl` / `batchController.ftl`）内置到生成器——用码匠生成的系统自带同款四层设防，不用每次手写。

---

## 如果这个项目帮到了你

- **点个 Star** ⭐：Gitee https://gitee.com/hustxiayuhong/CodeGen （无需登录代理，顺手一点）｜ GitHub https://github.com/hustxia/majiang-codegen —— 让更多开发者少写一天 CRUD
- **国内克隆**：直接用 Gitee 镜像：`git clone https://gitee.com/hustxiayuhong/CodeGen.git`
- **先看效果再决定**：[在线演示](https://hustxia.github.io/majiang-codegen/) 展示真实生成系统的首页与数据看板
- **遇到问题**：提 [Discussions](https://github.com/hustxia/majiang-codegen/discussions) 或 Issue，我会回复
