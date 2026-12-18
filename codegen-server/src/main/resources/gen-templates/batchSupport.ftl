package ${packageName}.support;

import java.util.Map;

/**
 * ${className} 批量操作基座（V9.33 能力包生成）。
 *
 * 生成产物只需实现一次，批量增改删/导入即自动具备。
 * 唯一性校验、字段白名单、乐观锁都只在 Support 里写一遍。
 */
public interface ${className}BatchSupport {

    /** 新增并返回主键；唯一键冲突抛 DuplicateKeyException */
    Object insert(Map<String, Object> fields);

    /** 部分更新：先 getById 带回原值，只 set 传入字段，version 条件更新 */
    String update(String id, Map<String, Object> fields);

    /** 逻辑删除，与修改共用 version */
    void delete(String id);

    /** 失败明细摘要 */
    String summarize(Map<String, Object> fields);
}
