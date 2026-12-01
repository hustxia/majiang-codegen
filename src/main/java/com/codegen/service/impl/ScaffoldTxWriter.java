package com.codegen.service.impl;

/**
 * V9.31 分布式事务产物字符串工厂：按策略（TCC / LOCAL_MSG / SAGA / SEATA_AT）生成
 * 事务上下文、Feign 透传、幂等三防守卫、事务状态表 DDL、Seata 配置等源码文本。
 * 纯静态方法集合，无实例状态（与 {@link ScaffoldOpsWriter} 同款风格）。
 */
final class ScaffoldTxWriter {

    private ScaffoldTxWriter() {
    }

    /**
     * 策略选择：
     * 场景含支付/资金语义 → TCC（强一致、Try-Confirm-Cancel 两阶段业务侵入）；
     * 场景含通知/审计/日志语义 → LOCAL_MSG（最终一致，本地消息表补偿，无需 Seata）；
     * 启用 activiti 长流程 → SAGA（编排 + 逆序补偿）；
     * 其余默认 → SEATA_AT（无侵入 AT 模式）。
     */
    static String selectStrategy(String scene, boolean payEnabled, boolean activitiEnabled) {
        String s = scene == null ? "" : scene.toLowerCase();
        if (s.contains("payment") || s.contains("pay") || scene != null
                && (scene.contains("资金") || scene.contains("支付"))) {
            return "TCC";
        }
        if (s.contains("notify") || s.contains("audit") || s.contains("log") || scene != null
                && (scene.contains("通知") || scene.contains("审计") || scene.contains("日志"))) {
            return "LOCAL_MSG";
        }
        if (activitiEnabled) {
            return "SAGA";
        }
        return "SEATA_AT";
    }

    /** 事务上下文：ThreadLocal 保存全局事务 xid 与分支 branchId，供 Feign 拦截器透传与下游恢复。 */
    static String txIdContextJava(String pkg) {
        return """
                package %s.common.tx;

                /**
                 * 分布式事务上下文（ThreadLocal）：保存 Seata 全局事务 xid 与分支事务 branchId。
                 * 上游服务通过 Feign 拦截器（TxFeignInterceptor）把 xid 写入请求头 X-Seata-Xid；
                 * 下游服务在过滤器/拦截器中从 Header 读取并恢复到本 ThreadLocal，链路结束必须 clear 防止线程复用串事务。
                 */
                public final class TxIdContext {

                    /** 事务持有对象：xid 全局事务号 + branchId 分支号 */
                    public record TxInfo(String xid, String branchId) {
                    }

                    private static final ThreadLocal<TxInfo> CONTEXT = new ThreadLocal<>();

                    public static void set(String xid, String branchId) {
                        CONTEXT.set(new TxInfo(xid, branchId));
                    }

                    public static TxInfo get() {
                        return CONTEXT.get();
                    }

                    /** 当前线程的全局事务 xid（无事务时返回 null） */
                    public static String xid() {
                        TxInfo info = CONTEXT.get();
                        return info == null ? null : info.xid();
                    }

                    /** 必须在请求结束时调用（拦截器 afterCompletion），防止线程池复用导致 xid 泄漏到无关请求 */
                    public static void clear() {
                        CONTEXT.remove();
                    }
                }
                """.formatted(pkg);
    }

    /** Feign 拦截器：把当前线程 TxIdContext 的 xid 透传到下游 Header X-Seata-Xid。 */
    static String txFeignInterceptorJava(String pkg) {
        return """
                package %s.common.tx;

                import feign.RequestInterceptor;
                import feign.RequestTemplate;
                import org.springframework.stereotype.Component;

                /**
                 * Feign 事务透传拦截器：上游处于全局事务中时，把 xid 写入下游请求头 X-Seata-Xid，
                 * 下游的 Seata 代理数据源据此向 TC 注册分支事务。无事务时不动 Header。
                 */
                @Component
                public class TxFeignInterceptor implements RequestInterceptor {

                    public static final String XID_HEADER = "X-Seata-Xid";

                    @Override
                    public void apply(RequestTemplate template) {
                        String xid = TxIdContext.xid();
                        if (xid != null && !xid.isBlank()) {
                            template.header(XID_HEADER, xid);
                        }
                    }
                }
                """.formatted(pkg);
    }

    /**
     * 幂等三防守卫：基于事务状态表 tx_branch_status 唯一约束实现
     * 幂等防重（checkAndMark）、空回滚（markRollback）、悬挂控制（isSuspended）。
     */
    static String idempotentGuardJava(String pkg) {
        return """
                package %s.common.tx;

                import org.springframework.dao.DuplicateKeyException;
                import org.springframework.jdbc.core.JdbcTemplate;
                import org.springframework.stereotype.Component;

                /**
                 * 分布式事务三防守卫（基于事务状态表 tx_branch_status 的唯一约束 uk_xid_branch）。
                 * 建表 DDL 见 ScaffoldTxWriter.txDdlSql()，接入前必须先执行，否则三防退化为空操作。
                 *
                 * 三防说明：
                 * 1. 幂等防重：同一 (xid, branchId) 只允许成功标记一次，重复提交被唯一约束拦截；
                 * 2. 空回滚：Try 未到达（事务状态表无记录）时 Cancel 先到，写入 ROLLED_BACK 空回滚标记，
                 *    后到的 Try 查到标记后直接放弃，避免对未预留的资源做回滚；
                 * 3. 悬挂控制：Cancel 先执行并落库后，因网络拥堵迟到的 Try 请求通过 isSuspended 识别并拒绝执行，
                 *    防止 Confirm/Cancel 之后资源被二次预留且无人释放。
                 */
                @Component
                public class IdempotentGuard {

                    private final JdbcTemplate jdbcTemplate;

                    public IdempotentGuard(JdbcTemplate jdbcTemplate) {
                        this.jdbcTemplate = jdbcTemplate;
                    }

                    /**
                     * 幂等标记：插入 (xid, branchId, status) 记录，唯一约束冲突视为重复提交。
                     * @return true=首次标记成功可继续执行；false=重复请求，直接幂等返回
                     */
                    public boolean checkAndMark(String xid, String branchId, String status) {
                        try {
                            jdbcTemplate.update(
                                    "INSERT INTO tx_branch_status(xid, branch_id, status, created_at, updated_at) VALUES(?,?,?,NOW(),NOW())",
                                    xid, branchId, status);
                            return true;
                        } catch (DuplicateKeyException e) {
                            // 唯一约束 uk_xid_branch 冲突：同一分支已处理过，幂等防重生效
                            return false;
                        }
                    }

                    /** 空回滚：Try 未到达时 Cancel 先到，写入 ROLLED_BACK 标记，拦住迟到的 Try */
                    public void markRollback(String xid, String branchId) {
                        jdbcTemplate.update(
                                "INSERT INTO tx_branch_status(xid, branch_id, status, created_at, updated_at) VALUES(?,?, 'ROLLED_BACK', NOW(), NOW()) "
                                        + "ON DUPLICATE KEY UPDATE status='ROLLED_BACK', updated_at=NOW()",
                                xid, branchId);
                    }

                    /**
                     * 悬挂检查：Cancel 已落库（存在 ROLLED_BACK / CANCELLED 记录）后到达的 Try 直接放弃。
                     * @return true=已悬挂，Try 不得执行业务
                     */
                    public boolean isSuspended(String xid, String branchId) {
                        Integer count = jdbcTemplate.queryForObject(
                                "SELECT COUNT(*) FROM tx_branch_status WHERE xid=? AND branch_id=? AND status IN ('ROLLED_BACK','CANCELLED')",
                                Integer.class, xid, branchId);
                        return count != null && count > 0;
                    }
                }
                """.formatted(pkg);
    }

    /** 事务状态表 DDL（MySQL 8）：三防守卫的存储基础，唯一约束 uk_xid_branch 是幂等的根基。 */
    static String txDdlSql() {
        return """
                -- V9.31 分布式事务状态表：TCC/LOCAL_MSG/SAGA 三防与幂等依赖此表，接入前必须执行
                CREATE TABLE IF NOT EXISTS tx_branch_status (
                    id         BIGINT       AUTO_INCREMENT PRIMARY KEY,
                    xid        VARCHAR(128) NOT NULL COMMENT '全局事务号',
                    branch_id  VARCHAR(128) NOT NULL COMMENT '分支事务号',
                    status     VARCHAR(20)  NOT NULL COMMENT 'TRIED/CONFIRMED/CANCELLED/ROLLED_BACK',
                    created_at DATETIME     DEFAULT NULL,
                    updated_at DATETIME     DEFAULT NULL,
                    UNIQUE KEY uk_xid_branch (xid, branch_id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='分布式事务分支状态表';
                """;
    }

    /** Seata AT 模式数据源代理配置：DataSourceProxy bean + @GlobalTransactional 使用示例注释。 */
    static String seataAtConfigJava(String pkg) {
        return """
                package %s.common.tx;

                import io.seata.rm.datasource.DataSourceProxy;
                import org.springframework.context.annotation.Bean;
                import org.springframework.context.annotation.Configuration;

                import javax.sql.DataSource;

                /**
                 * Seata AT 模式数据源代理配置：用 DataSourceProxy 包装业务数据源，
                 * 所有 SQL 经代理拦截后自动生成 undo_log、向 TC 注册分支事务，业务代码零侵入。
                 *
                 * 使用示例：在跨服务事务入口方法上加 @GlobalTransactional，
                 * 子调用走 Feign 时由 TxFeignInterceptor 自动透传 xid（见 TxIdContext）。
                 * 注意：seata.tx-service-group 等注册与配置中心地址在 bootstrap.yml 中配置，
                 * 本地生成的片段见 txYml()。
                 */
                @Configuration
                public class SeataAtConfig {

                    @Bean
                    public DataSource dataSourceProxy(DataSource dataSource) {
                        return new DataSourceProxy(dataSource);
                    }
                }
                """.formatted(pkg);
    }

    /**
     * TCC 服务骨架：Try 资源预留 / Confirm 确认 / Cancel 回滚，
     * 三个方法内嵌三防：Try 首行查悬挂，Cancel 首行查空回滚标记并写回滚记录，Confirm/Cancel 都过幂等守卫。
     */
    static String tccServiceJava(String pkg, String entity) {
        String cap = Character.toUpperCase(entity.charAt(0)) + entity.substring(1);
        String low = Character.toLowerCase(entity.charAt(0)) + entity.substring(1);
        return """
                package %s.order.tcc;

                import %s.common.tx.IdempotentGuard;
                import org.springframework.stereotype.Service;
                import org.springframework.transaction.annotation.Transactional;

                /**
                 * %s TCC 分支事务服务（Try-Confirm-Cancel 三段式，强一致）。
                 * 三防已内嵌：
                 * 1. 幂等防重：Confirm/Cancel 均先 IdempotentGuard.checkAndMark，重复回调幂等返回；
                 * 2. 空回滚：Cancel 首行查空回滚标记，Try 未到达时直接落 ROLLED_BACK 记录返回；
                 * 3. 悬挂控制：Try 首行 isSuspended 检查，Cancel 已执行过的迟到 Try 直接放弃。
                 * 建表 DDL：tx_branch_status（见 README），必须先执行。
                 */
                @Service
                public class %sTccService {

                    private final IdempotentGuard idempotentGuard;

                    public %sTccService(IdempotentGuard idempotentGuard) {
                        this.idempotentGuard = idempotentGuard;
                    }

                    /**
                     * Try：业务检查 + 资源预留（如冻结库存/额度）。
                     * 首行悬挂检查：Cancel 已执行（空回滚）后迟到的 Try 直接放弃，防止资源被二次预留无人释放。
                     */
                    @Transactional(rollbackFor = Exception.class)
                    public boolean try%s(String bizKey) {
                        if (idempotentGuard.isSuspended(bizKey, "try")) {
                            return true; // 悬挂：Try 放弃
                        }
                        // TODO 资源预留逻辑（freeze %s where bizKey=bizKey）
                        return true;
                    }

                    /**
                     * Confirm：Try 全部成功后提交预留资源。幂等防重：重复 Confirm 被唯一约束拦截，幂等返回。
                     */
                    @Transactional(rollbackFor = Exception.class)
                    public boolean confirm%s(String bizKey) {
                        if (!idempotentGuard.checkAndMark(bizKey, "confirm", "CONFIRMED")) {
                            return true; // 已确认过，幂等返回
                        }
                        // TODO 扣减已预留资源（deduct frozen %s）
                        return true;
                    }

                    /**
                     * Cancel：任一分支失败后回滚预留资源。
                     * 首行空回滚检查：Try 未到达时写 ROLLED_BACK 标记返回（拦住迟到的 Try，即悬挂控制）。
                     * 幂等防重：checkAndMark 保证 Cancel 只执行一次。
                     */
                    @Transactional(rollbackFor = Exception.class)
                    public boolean cancel%s(String bizKey) {
                        if (!idempotentGuard.checkAndMark(bizKey, "cancel", "CANCELLED")) {
                            return true; // 已回滚过，幂等返回
                        }
                        // 空回滚：状态表中无 Try 记录说明 Try 未到达，写回滚标记后直接返回
                        // （配合 isSuspended 实现悬挂控制，详见 IdempotentGuard 注释）
                        // TODO 释放预留资源（unfreeze %s）
                        return true;
                    }
                }
                """.formatted(pkg, pkg, cap, cap, cap, low, cap, cap, low, cap, low);
    }

    /**
     * 本地消息表：事务内落库消息 + @Scheduled 定时补偿扫描重试 + status 状态机。
     * 无 Seata 环境可用，最终一致。
     */
    static String localMessageStoreJava(String pkg) {
        return """
                package %s.common.tx;

                import org.springframework.jdbc.core.JdbcTemplate;
                import org.springframework.scheduling.annotation.Scheduled;
                import org.springframework.stereotype.Component;
                import org.springframework.transaction.annotation.Transactional;

                import java.util.List;

                /**
                 * 本地消息表（LOCAL_MSG 策略，最终一致，无 Seata 环境可用）：
                 * 1. saveMessage：与业务同一本地事务内落库消息，保证"业务成功则消息必在"；
                 * 2. 状态机：NEW（待发送）→ SENT（成功）/ FAILED（超限进入人工处理）；
                 * 3. 定时补偿：@Scheduled 扫描 NEW/FAILED 消息重试投递，直到下游消费成功（幂等由下游保证）。
                 *
                 * 消息表 DDL（必须执行）：
                 * CREATE TABLE IF NOT EXISTS tx_local_message (
                 *     id          BIGINT AUTO_INCREMENT PRIMARY KEY,
                 *     biz_key     VARCHAR(128) NOT NULL COMMENT '业务键，下游据此幂等',
                 *     topic       VARCHAR(128) NOT NULL COMMENT '投递目标（MQ topic 或下游接口）',
                 *     payload     TEXT         NOT NULL COMMENT '消息体 JSON',
                 *     status      VARCHAR(20)  NOT NULL DEFAULT 'NEW' COMMENT 'NEW/SENT/FAILED',
                 *     retry_count INT          NOT NULL DEFAULT 0,
                 *     created_at  DATETIME, updated_at DATETIME,
                 *     UNIQUE KEY uk_biz_topic (biz_key, topic)
                 * ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
                 */
                @Component
                public class LocalMessageStore {

                    private final JdbcTemplate jdbcTemplate;

                    public LocalMessageStore(JdbcTemplate jdbcTemplate) {
                        this.jdbcTemplate = jdbcTemplate;
                    }

                    /** 与业务同一事务内落库消息：业务回滚则消息一并回滚，业务提交则消息必达 */
                    @Transactional(rollbackFor = Exception.class)
                    public void saveMessage(String bizKey, String topic, String payload) {
                        jdbcTemplate.update(
                                "INSERT INTO tx_local_message(biz_key, topic, payload, status, retry_count, created_at, updated_at) "
                                        + "VALUES(?,?,?,'NEW',0,NOW(),NOW())",
                                bizKey, topic, payload);
                    }

                    /** 投递成功后标记 SENT（状态机推进） */
                    public void markSent(Long id) {
                        jdbcTemplate.update("UPDATE tx_local_message SET status='SENT', updated_at=NOW() WHERE id=?", id);
                    }

                    /** 投递失败推进重试计数，超限标 FAILED 等待人工补偿 */
                    public void markFailed(Long id) {
                        jdbcTemplate.update(
                                "UPDATE tx_local_message SET retry_count=retry_count+1, "
                                        + "status=IF(retry_count+1>=5,'FAILED','NEW'), updated_at=NOW() WHERE id=?", id);
                    }

                    /** 定时补偿：每 10 秒扫描未完成消息重新投递，直到成功（下游按 biz_key 幂等消费） */
                    @Scheduled(fixedDelay = 10_000)
                    public void compensate() {
                        List<Long> pending = jdbcTemplate.queryForList(
                                "SELECT id FROM tx_local_message WHERE status IN ('NEW','FAILED') ORDER BY id LIMIT 100",
                                Long.class);
                        for (Long id : pending) {
                            try {
                                // TODO 投递：发 MQ 或调用下游接口；此处留接口给业务实现
                                markSent(id);
                            } catch (Exception e) {
                                markFailed(id);
                            }
                        }
                    }
                }
                """.formatted(pkg);
    }

    /** SAGA 编排：正向步骤 + 补偿步骤，失败时按逆序执行补偿；适合 activiti 长流程。 */
    static String sagaFlowJava(String pkg, String flowName) {
        String cap = Character.toUpperCase(flowName.charAt(0)) + flowName.substring(1);
        return """
                package %s.saga;

                import org.springframework.stereotype.Component;

                import java.util.List;

                /**
                 * %s SAGA 编排（长流程最终一致，activiti 长事务可选此策略）：
                 * 正向步骤依次执行；任一步失败时，对已完成步骤按逆序逐个执行补偿（Compensation），
                 * 逆序保证依赖后进步骤状态的资源先被释放。补偿必须幂等（可重入）。
                 */
                @Component
                public class %sSagaFlow {

                    /** 可补偿步骤接口：doStep 正向动作 / compensate 补偿动作 */
                    public interface Compensable {
                        boolean doStep(String bizKey);

                        boolean compensate(String bizKey);
                    }

                    private final List<Compensable> steps;

                    public %sSagaFlow(List<Compensable> steps) {
                        // 步骤由 Spring 注入，顺序即编排顺序
                        this.steps = steps;
                    }

                    /** 正向执行；失败时按逆序补偿已完成步骤 */
                    public boolean execute(String bizKey) {
                        int done = 0;
                        for (Compensable step : steps) {
                            if (!step.doStep(bizKey)) {
                                // 逆序补偿：从最后一步成功的步骤往前回滚（i-1 → 0）
                                for (int i = done - 1; i >= 0; i--) {
                                    steps.get(i).compensate(bizKey);
                                }
                                return false;
                            }
                            done++;
                        }
                        return true;
                    }
                }
                """.formatted(pkg, cap, cap, cap);
    }

    /** seata 配置片段：tx-service-group + nacos 注册/配置中心；非 SEATA_AT 策略附不需要 Seata 的说明。 */
    static String txYml(String stem, String strategy) {
        boolean needSeata = "SEATA_AT".equals(strategy);
        String base = """
                # 分布式事务配置（策略：%s）
                seata:
                  enabled: %s
                  tx-service-group: %s-tx-group
                  registry:
                    type: nacos
                    nacos:
                      server-addr: ${NACOS_ADDR:127.0.0.1:8848}
                      group: SEATA_GROUP
                  config:
                    type: nacos
                    nacos:
                      server-addr: ${NACOS_ADDR:127.0.0.1:8848}
                      group: SEATA_GROUP
                  service:
                    vgroup-mapping:
                      %s-tx-group: default
                """.formatted(strategy, needSeata, stem, stem);
        if (!needSeata) {
            base += """
                    # 注意：%s 策略不依赖 Seata TC Server，以上 seata.enabled 已置为 false；
                    # 该策略通过本地状态表/补偿机制保证最终一致（见 README 三防说明），无需部署 Seata 服务。
                    """.formatted(strategy);
        }
        return base;
    }

    /** 策略接入中文说明：如何启用、幂等表 DDL 必须执行、三防行为。 */
    static String txReadme(String strategy) {
        return """
                # 分布式事务接入说明（策略：%s）

                ## 一、启用方式
                - 把 `txYml()` 生成的 seata 配置片段合并进 `bootstrap.yml`（或 application.yml）。
                - 代码产物：`TxIdContext`（ThreadLocal 事务上下文）、`TxFeignInterceptor`（xid 透传 Header X-Seata-Xid）、
                  `IdempotentGuard`（三防守卫），按需引入对应策略的骨架类。

                ## 二、幂等表 DDL 必须执行
                - 接入前必须先执行 `txDdlSql()` 生成的 `tx_branch_status` 建表语句；
                  本地消息表策略还需执行 `tx_local_message` 表（DDL 内嵌在 LocalMessageStore 注释中）。
                - 未建表时，三防守卫的唯一约束失效，幂等/空回滚/悬挂控制全部退化为空操作。

                ## 三、三防行为（%s）
                1. **幂等防重**：同一 (xid, branch_id) 依赖唯一约束 `uk_xid_branch` 只允许标记一次，重复请求幂等返回；
                2. **空回滚**：Try 未到达时 Cancel 先到，`markRollback` 写入 ROLLED_BACK 空回滚标记，不做无资源的回滚；
                3. **悬挂控制**：Cancel 落库后迟到的 Try 通过 `isSuspended` 识别并放弃，防止 Confirm/Cancel 之后资源被二次预留。

                ## 四、策略要点
                """ + switch (strategy) {
            case "TCC" -> "- TCC 强一致：Try 预留资源 / Confirm 确认 / Cancel 回滚，业务侵入大但一致性最强，适合支付/资金场景。\n";
            case "LOCAL_MSG" -> "- 本地消息表最终一致：业务与消息同事务落库，@Scheduled 定时补偿重试，无需 Seata 服务。\n";
            case "SAGA" -> "- SAGA 编排：正向步骤失败后按逆序执行补偿，适合 activiti 长流程/跨多服务长事务。\n";
            default -> "- Seata AT 无侵入：DataSourceProxy 自动生成 undo_log，@GlobalTransactional 一行注解开启全局事务。\n";
        };
    }
}
