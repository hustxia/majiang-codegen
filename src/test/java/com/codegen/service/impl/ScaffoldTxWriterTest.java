package com.codegen.service.impl;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * V9.31 分布式事务产物工厂单测：策略选择、DDL、三防守卫、TCC/本地消息/SAGA 产物关键内容。
 */
class ScaffoldTxWriterTest {

    @Test
    void 支付场景应选择TCC策略() {
        assertEquals("TCC", ScaffoldTxWriter.selectStrategy("payment 下单", true, false));
        assertEquals("TCC", ScaffoldTxWriter.selectStrategy("资金结算", false, false));
        assertEquals("TCC", ScaffoldTxWriter.selectStrategy("订单支付", false, false));
    }

    @Test
    void 通知审计日志场景应选择本地消息表策略() {
        assertEquals("LOCAL_MSG", ScaffoldTxWriter.selectStrategy("notify 回调", false, false));
        assertEquals("LOCAL_MSG", ScaffoldTxWriter.selectStrategy("审计流水", false, false));
        assertEquals("LOCAL_MSG", ScaffoldTxWriter.selectStrategy("操作日志", false, false));
        assertEquals("LOCAL_MSG", ScaffoldTxWriter.selectStrategy("消息通知", false, true));
    }

    @Test
    void 启用activiti时应选择SAGA策略() {
        assertEquals("SAGA", ScaffoldTxWriter.selectStrategy("审批流", false, true));
        assertEquals("SAGA", ScaffoldTxWriter.selectStrategy("普通业务", true, true));
    }

    @Test
    void 默认场景应选择SEATA_AT策略() {
        assertEquals("SEATA_AT", ScaffoldTxWriter.selectStrategy("普通CRUD", false, false));
        assertEquals("SEATA_AT", ScaffoldTxWriter.selectStrategy(null, false, false));
    }

    @Test
    void 事务状态表DDL应包含唯一约束与关键字段() {
        String ddl = ScaffoldTxWriter.txDdlSql();
        assertTrue(ddl.contains("UNIQUE KEY uk_xid_branch"), "DDL 必须包含唯一约束 uk_xid_branch");
        assertTrue(ddl.contains("xid"), "DDL 必须包含 xid 字段");
        assertTrue(ddl.contains("branch_id"), "DDL 必须包含 branch_id 字段");
    }

    @Test
    void 幂等守卫应包含三防方法() {
        String java = ScaffoldTxWriter.idempotentGuardJava("com.demo");
        assertTrue(java.contains("checkAndMark"), "缺少幂等防重方法 checkAndMark");
        assertTrue(java.contains("markRollback"), "缺少空回滚方法 markRollback");
        assertTrue(java.contains("isSuspended"), "缺少悬挂检查方法 isSuspended");
        assertTrue(java.contains("package com.demo.common.tx"), "包名占位未替换");
    }

    @Test
    void TCC服务应包含三段式方法与幂等守卫() {
        String java = ScaffoldTxWriter.tccServiceJava("com.demo", "order");
        assertTrue(java.toLowerCase().contains("try"), "缺少 try 方法");
        assertTrue(java.contains("confirm"), "缺少 confirm 方法");
        assertTrue(java.contains("cancel"), "缺少 cancel 方法");
        assertTrue(java.contains("IdempotentGuard"), "TCC 必须引用 IdempotentGuard 三防守卫");
    }

    @Test
    void 本地消息表应包含定时补偿与中文说明() {
        String java = ScaffoldTxWriter.localMessageStoreJava("com.demo");
        assertTrue(java.contains("@Scheduled"), "本地消息表必须有 @Scheduled 定时补偿");
        assertTrue(java.contains("补偿"), "必须包含补偿相关中文说明");
    }

    @Test
    void SAGA编排应包含逆序补偿() {
        String java = ScaffoldTxWriter.sagaFlowJava("com.demo", "approvalFlow");
        assertTrue(java.contains("逆序"), "SAGA 必须包含逆序补偿说明");
        assertTrue(java.contains("compensate"), "必须包含 compensate 补偿动作");
        assertTrue(java.contains("Compensable"), "必须包含 Compensable 接口");
    }

    @Test
    void 事务YML应包含事务组配置() {
        String yml = ScaffoldTxWriter.txYml("demo-project", "SEATA_AT");
        assertTrue(yml.contains("tx-service-group"), "seata 配置必须包含 tx-service-group");
        assertTrue(yml.contains("demo-project-tx-group"), "事务组应使用 stem 拼接");
        assertFalse(yml.contains("不依赖 Seata TC Server"), "SEATA_AT 策略不应提示无需 Seata");
    }

    @Test
    void 非SEATA_AT策略的YML应说明无需Seata服务() {
        String yml = ScaffoldTxWriter.txYml("demo-project", "LOCAL_MSG");
        assertTrue(yml.contains("tx-service-group"), "配置片段仍应包含 tx-service-group 结构");
        assertTrue(yml.contains("不依赖 Seata TC Server"), "非 SEATA_AT 策略必须说明无需 Seata 服务");
    }

    @Test
    void 中文README应包含启用方式与三防说明() {
        String readme = ScaffoldTxWriter.txReadme("TCC");
        assertTrue(readme.contains("启用"), "README 必须说明如何启用");
        assertTrue(readme.contains("必须执行"), "README 必须强调幂等表 DDL 必须执行");
        assertTrue(readme.contains("幂等"), "README 必须说明幂等防重");
        assertTrue(readme.contains("空回滚"), "README 必须说明空回滚");
        assertTrue(readme.contains("悬挂"), "README 必须说明悬挂控制");
    }
}
