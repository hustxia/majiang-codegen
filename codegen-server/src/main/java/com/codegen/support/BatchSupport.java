package com.codegen.support;

import java.util.Map;

/**
 * 批量能力泛型基座：生成产物按业务实体实现一次，批量增改删/导入即自动具备。
 *
 * <p>单一实现原则：唯一性校验、字段映射、乐观锁更新都只在 Support 实现里写一遍，
 * Controller / Executor 不重复任何业务规则。
 */
public interface BatchSupport<T> {

    String bizType();

    /** 新增：由 fields 构造实体并返回主键，业务唯一性冲突抛 DuplicateKeyException */
    Object insert(Map<String, Object> fields);

    /** 修改：先 getById 带回原值（FieldStrategy.IGNORED 老坑），只 set 传入字段，version 条件更新 */
    String update(String id, Map<String, Object> fields);

    /** 删除：逻辑删除，与修改共用 version */
    void delete(String id);

    /** 摘要，仅用于失败明细诊断，不写敏感大字段 */
    String summarize(Map<String, Object> fields);
}
