package com.codegen.service.impl;

/**
 * V10.11 RocketMQ 消息能力包产物字符串工厂：纯静态方法集合，无实例状态。
 *
 * <p>落地三条实测约束：
 * 1. Topic 启动前预创建，避免自动建 Topic 致首次事务消息 ~10s 延迟（坑库 环境与工具链 N+29）；
 * 2. Git Bash 下 mqadmin 用分号类路径直调 Java，绕开冒号 classpath 的 ClassNotFound；
 * 3. 事务消息回查查本地台账行，消费幂等与业务同事务并设唯一索引兜底（后端知识库）。
 */
final class ScaffoldMqWriter {

    private ScaffoldMqWriter() {
    }

    /** 条件追加 pom 依赖；mqOn=false 时原样返回，保证零 diff。 */
    static String withMqDependencies(String pomXml, boolean mqOn) {
        if (!mqOn || pomXml == null) {
            return pomXml;
        }
        int idx = pomXml.lastIndexOf("</dependencies>");
        if (idx < 0) {
            return pomXml;
        }
        // 必须插在顶层 <dependencies> 内，不能匹配 dependencyManagement 里第一个 </dependencies>
        String deps = "        <!-- V10.11 RocketMQ 消息能力包（Spring Boot 3 / Jakarta 兼容） -->\n"
                + "        <dependency>\n"
                + "            <groupId>org.apache.rocketmq</groupId>\n"
                + "            <artifactId>rocketmq-spring-boot-starter</artifactId>\n"
                + "            <version>2.3.1</version>\n"
                + "        </dependency>\n";
        return pomXml.substring(0, idx) + deps + "    " + pomXml.substring(idx);
    }

    /** 条件追加 application.yml 顶层配置段；mqOn=false 时原样返回，保证零 diff。 */
    static String withMqYml(String yml, boolean mqOn, String project) {
        if (!mqOn || yml == null) {
            return yml;
        }
        String prefix = ScaffoldCacheWriter.normalizedPrefix(project);
        String block = "\n# V10.11 RocketMQ 消息能力包：Topic 由 scripts/init-topics.sh 预创建（坑库 N+29）\n"
                + "rocketmq:\n"
                + "  name-server: ${RMQ_NAMESRV:127.0.0.1:9876}\n"
                + "  producer:\n"
                + "    group: " + prefix + "-producer\n"
                + "    send-timeout: 10000\n"
                + "    retry-times-when-send-failed: 2\n"
                + "  consumer:\n"
                + "    group: " + prefix + "-consumer\n"
                + "mq:\n"
                + "  topic-prefix: " + prefix + "\n"
                + "  auto-create-topic: false\n"
                + "  consume-max-retry: 3\n"
                + "  dlq-suffix: DLQ\n"
                + "  mock: ${MQ_MOCK:false}\n";
        return yml + block;
    }

    /** compose 条件追加 Redis / RocketMQ 容器；两开关均 OFF 时原样返回，保证零 diff。 */
    static String withMiddlewareCompose(String compose, boolean cacheOn, boolean mqOn, String project) {
        if (compose == null || (!cacheOn && !mqOn)) {
            return compose;
        }
        String prefix = ScaffoldCacheWriter.normalizedPrefix(project);
        StringBuilder services = new StringBuilder();
        StringBuilder volumes = new StringBuilder();
        StringBuilder env = new StringBuilder();
        if (cacheOn) {
            services.append("  redis:\n"
                    + "    image: redis:7-alpine\n"
                    + "    container_name: " + prefix + "-redis\n"
                    + "    ports:\n"
                    + "      - \"6379:6379\"\n"
                    + "    volumes:\n"
                    + "      - redis-data:/data\n"
                    + "    healthcheck:\n"
                    + "      test: [\"CMD\", \"redis-cli\", \"ping\"]\n"
                    + "      interval: 5s\n"
                    + "      retries: 20\n\n");
            volumes.append("  redis-data:\n");
            env.append("      REDIS_HOST: redis\n");
        }
        if (mqOn) {
            services.append("  namesrv:\n"
                    + "    image: apache/rocketmq:5.3.1\n"
                    + "    container_name: " + prefix + "-namesrv\n"
                    + "    command: sh mqnamesrv\n"
                    + "    ports:\n"
                    + "      - \"9876:9876\"\n\n"
                    + "  broker:\n"
                    + "    image: apache/rocketmq:5.3.1\n"
                    + "    container_name: " + prefix + "-broker\n"
                    + "    command: sh mqbroker -n namesrv:9876 -c /home/rocketmq/rocketmq-5.3.1/conf/broker.conf autoCreateTopicEnable=false\n"
                    + "    ports:\n"
                    + "      - \"10911:10911\"\n"
                    + "      - \"10912:10912\"\n"
                    + "      - \"10909:10909\"\n"
                    + "    volumes:\n"
                    + "      - broker-data:/home/rocketmq/store\n"
                    + "    depends_on:\n"
                    + "      - namesrv\n\n");
            volumes.append("  broker-data:\n");
            env.append("      RMQ_NAMESRV: namesrv:9876\n");
        }
        String result = compose;
        if (env.length() > 0 && result.contains("    environment:\n")) {
            result = result.replaceFirst("    environment:\\n",
                    java.util.regex.Matcher.quoteReplacement("    environment:\n" + env));
        }
        if (result.contains("\nvolumes:\n")) {
            result = result.replaceFirst("\nvolumes:\\n",
                    java.util.regex.Matcher.quoteReplacement("\n" + services + "volumes:\n" + volumes));
        } else {
            result = result + "\n" + services + "volumes:\n" + volumes;
        }
        return result;
    }

    static String mqTopicsJava(String pkg, String prefix) {
        return """
                package %s.common.mq;

                /** V10.11 Topic / Tag / ConsumerGroup 命名常量：禁止散落字符串。 */
                public final class MqTopics {

                    public static final String PREFIX = "%s";
                    public static final String SAMPLE_TOPIC = PREFIX + "-domain-event";
                    public static final String CACHE_INVALIDATE_TOPIC = PREFIX + "-cache-invalidate";
                    public static final String TAG_CREATE = "CREATE";
                    public static final String TAG_UPDATE = "UPDATE";
                    public static final String TAG_CACHE_INVALIDATE = "INVALIDATE";
                    public static final String CACHE_INVALIDATE_GROUP = PREFIX + "-cache-invalidate-group";
                    public static final String SAMPLE_CONSUMER_GROUP = PREFIX + "-sample-consumer";

                    private MqTopics() {
                    }

                    /** 业务事件 Topic 命名：{project}-{domain}-{event} */
                    public static String of(String domain, String event) {
                        return PREFIX + "-" + domain + "-" + event;
                    }
                }
                """.formatted(pkg, prefix);
    }

    static String mqProducerJava(String pkg) {
        return """
                package %s.common.mq;

                import org.apache.rocketmq.client.producer.SendCallback;
                import org.apache.rocketmq.client.producer.SendResult;
                import org.apache.rocketmq.spring.core.RocketMQTemplate;
                import org.slf4j.Logger;
                import org.slf4j.LoggerFactory;
                import org.springframework.beans.factory.annotation.Value;
                import org.springframework.messaging.Message;
                import org.springframework.messaging.support.MessageBuilder;
                import org.springframework.stereotype.Component;

                import java.nio.charset.StandardCharsets;

                /**
                 * V10.11 RocketMQ 生产者：同步 / 异步 / 事务三态发送。
                 * 统一透传 traceId（MDC）与 X-Seata-Xid（请求头），消费端可恢复链路。
                 */
                @Component
                public class MqProducer {

                    private static final Logger log = LoggerFactory.getLogger(MqProducer.class);
                    private final RocketMQTemplate rocketMQTemplate;

                    @Value("${mq.mock:false}")
                    private boolean mock;

                    public MqProducer(RocketMQTemplate rocketMQTemplate) {
                        this.rocketMQTemplate = rocketMQTemplate;
                    }

                    public SendResult sendSync(String topic, String tag, String body, String bizKey) {
                        Message<String> message = build(topic + ":" + tag, body, bizKey);
                        if (mock) {
                            log.info("[mq-mock] sendSync topic={} tag={} key={}", topic, tag, bizKey);
                            return new SendResult();
                        }
                        SendResult result = rocketMQTemplate.syncSend(topic + ":" + tag, message);
                        if (result == null || result.getSendStatus() == null) {
                            throw new IllegalStateException("MQ send failed: " + topic);
                        }
                        return result;
                    }

                    public void sendAsync(String topic, String tag, String body, String bizKey) {
                        Message<String> message = build(topic + ":" + tag, body, bizKey);
                        if (mock) {
                            log.info("[mq-mock] sendAsync topic={} tag={} key={}", topic, tag, bizKey);
                            return;
                        }
                        rocketMQTemplate.asyncSend(topic + ":" + tag, message, new SendCallback() {
                            @Override
                            public void onSuccess(SendResult sendResult) {
                                log.debug("[mq-async] ok topic={} key={}", topic, bizKey);
                            }

                            @Override
                            public void onException(Throwable e) {
                                log.error("[mq-async] fail topic={} key={}", topic, bizKey, e);
                            }
                        });
                    }

                    public SendResult sendTransaction(String topic, String tag, String body, String bizKey, Object localArg) {
                        Message<String> message = build(topic + ":" + tag, body, bizKey);
                        if (mock) {
                            log.info("[mq-mock] sendTransaction topic={} tag={} key={}", topic, tag, bizKey);
                            return new SendResult();
                        }
                        return rocketMQTemplate.sendMessageInTransaction(topic + ":" + tag, message, localArg);
                    }

                    private Message<String> build(String destination, String body, String bizKey) {
                        String traceId = org.slf4j.MDC.get("traceId");
                        MessageBuilder<String> builder = MessageBuilder.withPayload(body == null ? "" : body)
                                .setHeader("KEYS", bizKey == null ? "" : bizKey)
                                .setHeader("DESTINATION", destination);
                        if (traceId != null && !traceId.isBlank()) {
                            builder.setHeader("traceId", traceId);
                        }
                        return builder.build();
                    }

                    /** 缓存失效广播：仅双开时由业务写操作调用。 */
                    public void publishCacheInvalidate(String keyPrefix) {
                        String body = "{\\"keyPrefix\\":\\"" + keyPrefix + "\\"}";
                        sendAsync(MqTopics.CACHE_INVALIDATE_TOPIC, MqTopics.TAG_CACHE_INVALIDATE,
                                body, MqTopics.CACHE_INVALIDATE_TOPIC + ":" + keyPrefix);
                    }
                }
                """.formatted(pkg);
    }

    static String mqTransactionListenerJava(String pkg) {
        return """
                package %s.common.mq;

                import org.apache.rocketmq.spring.annotation.RocketMQTransactionListener;
                import org.apache.rocketmq.spring.core.RocketMQLocalTransactionListener;
                import org.apache.rocketmq.spring.core.RocketMQLocalTransactionState;
                import org.springframework.jdbc.core.JdbcTemplate;
                import org.springframework.messaging.Message;
                import org.springframework.stereotype.Component;

                import java.nio.charset.StandardCharsets;

                /**
                 * V10.11 事务消息回查：以本地事务台账 tx_local_message 为唯一依据（与 V9.31 LOCAL_MSG 共用表）。
                 * 关键约束（后端知识库）：不能查业务表——业务表可能有逻辑删除，会把已提交事务误判为 ROLLBACK；
                 * 中间态必须返回 UNKNOWN，让 Broker 继续回查，避免丢消息或放错误消息。
                 */
                @Component
                @RocketMQTransactionListener
                public class MqTransactionListener implements RocketMQLocalTransactionListener {

                    private final JdbcTemplate jdbcTemplate;

                    public MqTransactionListener(JdbcTemplate jdbcTemplate) {
                        this.jdbcTemplate = jdbcTemplate;
                    }

                    @Override
                    public RocketMQLocalTransactionState executeLocalTransaction(Message msg, Object arg) {
                        // 业务应在同事务内写 tx_local_message 后再调用 sendTransaction；
                        // 这里只校验台账是否已落库，未落库直接回滚半消息。
                        String bizKey = String.valueOf(msg.getHeaders().get("KEYS"));
                        return existsCommitted(bizKey)
                                ? RocketMQLocalTransactionState.COMMIT
                                : RocketMQLocalTransactionState.ROLLBACK;
                    }

                    @Override
                    public RocketMQLocalTransactionState checkLocalTransaction(Message msg) {
                        String bizKey = String.valueOf(msg.getHeaders().get("KEYS"));
                        if (existsCommitted(bizKey)) {
                            return RocketMQLocalTransactionState.COMMIT;
                        }
                        // 台账尚未落库：可能是本地事务仍在执行，返回 UNKNOWN 等待 Broker 下一次回查
                        return RocketMQLocalTransactionState.UNKNOWN;
                    }

                    private boolean existsCommitted(String bizKey) {
                        if (bizKey == null || bizKey.isBlank() || "null".equals(bizKey)) {
                            return false;
                        }
                        Integer cnt = jdbcTemplate.queryForObject(
                                "SELECT COUNT(*) FROM tx_local_message WHERE biz_key=? AND status IN ('NEW','SENT')",
                                Integer.class, bizKey);
                        return cnt != null && cnt > 0;
                    }
                }
                """.formatted(pkg);
    }

    static String mqIdempotentStoreJava(String pkg) {
        return """
                package %s.common.mq;

                import org.springframework.dao.DuplicateKeyException;
                import org.springframework.jdbc.core.JdbcTemplate;
                import org.springframework.stereotype.Component;

                /**
                 * V10.11 消费幂等存储：业务唯一键 / msgId 落 sys_mq_message，唯一索引兜底。
                 * 调用方必须在同一本地事务内先 tryClaim 再执行业务，避免「消费成功但去重标记未落」。
                 */
                @Component
                public class MqIdempotentStore {

                    private final JdbcTemplate jdbcTemplate;

                    public MqIdempotentStore(JdbcTemplate jdbcTemplate) {
                        this.jdbcTemplate = jdbcTemplate;
                    }

                    /** @return true=首次消费；false=重复消息，直接 ACK 跳过 */
                    public boolean tryClaim(String msgId, String bizKey, String topic, String tag, String payload) {
                        try {
                            jdbcTemplate.update(
                                    "INSERT INTO sys_mq_message(msg_id, biz_key, topic, tag, status, consume_count, payload) "
                                            + "VALUES(?,?,?,?, 'PROCESSING', 1, ?)",
                                    msgId, bizKey, topic, tag, payload);
                            return true;
                        } catch (DuplicateKeyException e) {
                            return false;
                        }
                    }

                    public void markDone(String msgId) {
                        jdbcTemplate.update("UPDATE sys_mq_message SET status='CONSUMED', error_msg=NULL WHERE msg_id=?", msgId);
                    }

                    public void markFailed(String msgId, String error) {
                        jdbcTemplate.update("UPDATE sys_mq_message SET status='FAILED', consume_count=consume_count+1, error_msg=? WHERE msg_id=?",
                                error == null ? "" : error.substring(0, Math.min(1000, error.length())), msgId);
                    }
                }
                """.formatted(pkg);
    }

    static String mqConsumerBaseJava(String pkg) {
        return """
                package %s.common.mq;

                import org.apache.rocketmq.common.message.MessageExt;
                import org.slf4j.Logger;
                import org.slf4j.LoggerFactory;
                import org.springframework.beans.factory.annotation.Value;
                import org.springframework.transaction.annotation.Transactional;

                import java.nio.charset.StandardCharsets;

                /**
                 * V10.11 消费模板：恢复 traceId → 幂等占位 → 业务处理 → 标记完成；
                 * 异常向上抛以触发 RocketMQ 重试，超限由 Broker 转死信 Topic（%%DLQ%% + consumerGroup），
                 * 同时落 sys_mq_dead_letter 供人工排查。
                 */
                public abstract class MqConsumerBase {

                    private static final Logger log = LoggerFactory.getLogger(MqConsumerBase.class);
                    private final MqIdempotentStore idempotentStore;
                    private final MqDeadLetterService deadLetterService;

                    @Value("${mq.consume-max-retry:3}")
                    private int maxRetry;

                    protected MqConsumerBase(MqIdempotentStore idempotentStore, MqDeadLetterService deadLetterService) {
                        this.idempotentStore = idempotentStore;
                        this.deadLetterService = deadLetterService;
                    }

                    @Transactional(rollbackFor = Exception.class)
                    public final void consume(MessageExt ext) {
                        String traceId = ext.getUserProperty("traceId");
                        if (traceId != null && !traceId.isBlank()) {
                            org.slf4j.MDC.put("traceId", traceId);
                        }
                        String msgId = ext.getMsgId();
                        String body = new String(ext.getBody(), StandardCharsets.UTF_8);
                        String bizKey = ext.getKeys();
                        try {
                            if (!idempotentStore.tryClaim(msgId, bizKey, ext.getTopic(), ext.getTags(), body)) {
                                log.info("[mq-dup] msgId={} skipped", msgId);
                                return;
                            }
                            doHandle(ext, body);
                            idempotentStore.markDone(msgId);
                        } catch (RuntimeException e) {
                            idempotentStore.markFailed(msgId, e.getMessage());
                            if (ext.getReconsumeTimes() >= maxRetry) {
                                deadLetterService.save(ext, body, e);
                            }
                            throw e;
                        } finally {
                            org.slf4j.MDC.remove("traceId");
                        }
                    }

                    /** 子类实现具体业务；异常会被事务回滚并触发重试。 */
                    protected abstract void doHandle(MessageExt ext, String body);
                }
                """.formatted(pkg);
    }

    static String mqDeadLetterServiceJava(String pkg) {
        return """
                package %s.common.mq;

                import org.apache.rocketmq.common.message.MessageExt;
                import org.springframework.jdbc.core.JdbcTemplate;
                import org.springframework.stereotype.Component;

                import java.io.PrintWriter;
                import java.io.StringWriter;

                /** V10.11 死信落库：超限消息保留原始 body 与异常栈，供人工排查与重放。 */
                @Component
                public class MqDeadLetterService {

                    private final JdbcTemplate jdbcTemplate;

                    public MqDeadLetterService(JdbcTemplate jdbcTemplate) {
                        this.jdbcTemplate = jdbcTemplate;
                    }

                    public void save(MessageExt ext, String body, Throwable error) {
                        StringWriter sw = new StringWriter();
                        error.printStackTrace(new PrintWriter(sw));
                        jdbcTemplate.update(
                                "INSERT INTO sys_mq_dead_letter(msg_id, topic, tag, biz_key, payload, retry_count, error_stack) "
                                        + "VALUES(?,?,?,?,?,?,?)",
                                ext.getMsgId(), ext.getTopic(), ext.getTags(), ext.getKeys(),
                                body, ext.getReconsumeTimes(), sw.toString().substring(0, Math.min(4000, sw.toString().length())));
                    }
                }
                """.formatted(pkg);
    }

    /** 仅 mqEnabled && txEnabled && LOCAL_MSG 生成：复用 V9.31 tx_local_message，不重复建表。 */
    static String localMessageRelayJava(String pkg) {
        return """
                package %s.common.mq;

                import org.apache.rocketmq.client.producer.SendResult;
                import org.slf4j.Logger;
                import org.slf4j.LoggerFactory;
                import org.springframework.jdbc.core.JdbcTemplate;
                import org.springframework.scheduling.annotation.Scheduled;
                import org.springframework.stereotype.Component;

                import java.util.List;
                import java.util.Map;

                /**
                 * V10.11 本地消息表投递器：扫描 V9.31 tx_local_message 的 NEW/FAILED 记录，
                 * 发送 RocketMQ 成功后回写 SENT，失败留待下轮补投（消费端靠 MqIdempotentStore 幂等）。
                 */
                @Component
                public class LocalMessageRelay {

                    private static final Logger log = LoggerFactory.getLogger(LocalMessageRelay.class);
                    private final JdbcTemplate jdbcTemplate;
                    private final MqProducer producer;

                    public LocalMessageRelay(JdbcTemplate jdbcTemplate, MqProducer producer) {
                        this.jdbcTemplate = jdbcTemplate;
                        this.producer = producer;
                    }

                    @Scheduled(fixedDelayString = "${mq.relay-interval-ms:3000}")
                    public void relay() {
                        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                                "SELECT id, biz_key, topic, payload FROM tx_local_message "
                                        + "WHERE status IN ('NEW','FAILED') ORDER BY id LIMIT 100");
                        for (Map<String, Object> row : rows) {
                            String topic = String.valueOf(row.get("topic"));
                            String payload = String.valueOf(row.get("payload"));
                            String bizKey = String.valueOf(row.get("biz_key"));
                            try {
                                SendResult result = producer.sendSync(topic, MqTopics.TAG_CREATE, payload, bizKey);
                                jdbcTemplate.update("UPDATE tx_local_message SET status='SENT', updated_at=NOW() WHERE id=?",
                                        row.get("id"));
                                log.debug("[mq-relay] sent id={} topic={} status={}", row.get("id"), topic,
                                        result == null ? "MOCK" : result.getSendStatus());
                            } catch (Exception e) {
                                jdbcTemplate.update(
                                        "UPDATE tx_local_message SET status='FAILED', retry_count=retry_count+1, updated_at=NOW() WHERE id=?",
                                        row.get("id"));
                                log.warn("[mq-relay] retry later id={} topic={} err={}", row.get("id"), topic, e.getMessage());
                            }
                        }
                    }
                }
                """.formatted(pkg);
    }

    static String mqMessageDdlSql() {
        return """
                -- V10.11 RocketMQ 消息能力包：消费幂等表 + 死信表（utf8mb4，幂等建表）
                CREATE TABLE IF NOT EXISTS sys_mq_message (
                    id             BIGINT       NOT NULL COMMENT '雪花ID',
                    msg_id         VARCHAR(128) NOT NULL COMMENT 'RocketMQ msgId',
                    biz_key        VARCHAR(128) NOT NULL DEFAULT '' COMMENT '业务幂等键(KEYS)',
                    topic          VARCHAR(128) NOT NULL DEFAULT '' COMMENT '主题',
                    tag            VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '标签',
                    status         VARCHAR(20)  NOT NULL DEFAULT 'PROCESSING' COMMENT 'PROCESSING/CONSUMED/FAILED',
                    consume_count  INT          NOT NULL DEFAULT 1 COMMENT '消费次数',
                    payload        TEXT         COMMENT '消息体',
                    error_msg      VARCHAR(1000) DEFAULT '' COMMENT '最近异常摘要',
                    create_by      BIGINT       DEFAULT NULL,
                    create_time    DATETIME     DEFAULT CURRENT_TIMESTAMP,
                    update_by      BIGINT       DEFAULT NULL,
                    update_time    DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                    deleted        TINYINT      NOT NULL DEFAULT 0,
                    PRIMARY KEY (id),
                    UNIQUE KEY uk_msg_id (msg_id),
                    UNIQUE KEY uk_biz_key (topic, biz_key)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='V10.11 MQ 消费幂等台账';

                CREATE TABLE IF NOT EXISTS sys_mq_dead_letter (
                    id           BIGINT       NOT NULL COMMENT '雪花ID',
                    msg_id       VARCHAR(128) NOT NULL COMMENT 'RocketMQ msgId',
                    topic        VARCHAR(128) NOT NULL DEFAULT '' COMMENT '主题',
                    tag          VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '标签',
                    biz_key      VARCHAR(128) NOT NULL DEFAULT '' COMMENT '业务幂等键',
                    payload      TEXT         COMMENT '原始消息体',
                    retry_count  INT          NOT NULL DEFAULT 0 COMMENT '已重试次数',
                    error_stack  TEXT         COMMENT '异常堆栈(截断4000字符)',
                    replayed     TINYINT      NOT NULL DEFAULT 0 COMMENT '0=待处理 1=已人工重放',
                    create_by    BIGINT       DEFAULT NULL,
                    create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP,
                    update_by    BIGINT       DEFAULT NULL,
                    update_time  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                    deleted      TINYINT      NOT NULL DEFAULT 0,
                    PRIMARY KEY (id),
                    KEY idx_dlq_topic (topic, create_time)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='V10.11 MQ 死信台账';

                -- V9.31 本地消息表（与 LocalMessageStore / MqTransactionListener 共用，避免重复建表）
                CREATE TABLE IF NOT EXISTS tx_local_message (
                    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
                    biz_key     VARCHAR(128) NOT NULL COMMENT '业务键，下游据此幂等',
                    topic       VARCHAR(128) NOT NULL COMMENT '投递目标 topic',
                    payload     TEXT         NOT NULL COMMENT '消息体 JSON',
                    status      VARCHAR(20)  NOT NULL DEFAULT 'NEW' COMMENT 'NEW/SENT/FAILED',
                    retry_count INT          NOT NULL DEFAULT 0,
                    created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP,
                    updated_at  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                    PRIMARY KEY (id),
                    UNIQUE KEY uk_biz_topic (biz_key, topic)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='本地消息表（V9.31/V10.11 共用）';
                """;
    }

    /** Topic 预创建脚本：Windows Git Bash 下必须用分号类路径直调 MQAdminStartup（坑库 N+29）。 */
    static String initTopicsSh(String prefix) {
        return "#!/usr/bin/env bash\n"
                + "# V10.11 Topic 预创建：Broker 就绪后执行，避免首次事务消息被自动建 Topic 拖慢 ~10s。\n"
                + "# Git Bash 下不要直接跑 bin/mqadmin（冒号 classpath 会 ClassNotFound），用分号类路径直调 Java。\n"
                + "set -euo pipefail\n"
                + "NAMESRV=\"${RMQ_NAMESRV:-127.0.0.1:9876}\"\n"
                + "RMQ_WIN=\"${RMQ_HOME_WIN:-D:/tool/rocketmq}\"\n"
                + "CLUSTER=\"${RMQ_CLUSTER:-DefaultCluster}\"\n"
                + "TOPICS=(\"" + prefix + "-domain-event\" \"" + prefix + "-cache-invalidate\")\n"
                + "for t in \"${TOPICS[@]}\"; do\n"
                + "  echo \"[init-topics] ensure $t\"\n"
                + "  java -cp \"$RMQ_WIN/conf;$RMQ_WIN/lib/*\" org.apache.rocketmq.tools.command.MQAdminStartup \\\n"
                + "    updateTopic -n \"$NAMESRV\" -c \"$CLUSTER\" -t \"$t\" || true\n"
                + "done\n"
                + "echo \"[init-topics] done\"\n";
    }
}
