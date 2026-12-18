package com.codegen.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.codegen.entity.GenTable;
import com.codegen.mapper.GenTableMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * gen_table 的批量基座实现：白名单字段 + 业务唯一性校验 + 带回原值的部分更新 + 乐观锁。
 *
 * <p>projectId 配了 FieldStrategy.IGNORED，绝不允许出现在批量字段白名单里——
 * 否则一次批量修改会把整批表的系统归属清空（坑库 34）。
 */
@Slf4j
@Component
public class GenTableBatchSupport implements BatchSupport<GenTable> {

    private final GenTableMapper mapper;

    public GenTableBatchSupport(GenTableMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public String bizType() {
        return "gen_table";
    }

    @Override
    public Object insert(Map<String, Object> fields) {
        String tableName = str(fields.get("tableName"));
        if (tableName.isEmpty()) {
            throw new IllegalArgumentException("tableName 必填");
        }
        Long exists = mapper.selectCount(new LambdaQueryWrapper<GenTable>()
                .eq(GenTable::getTableName, tableName).eq(GenTable::getDeleted, 0));
        if (exists != null && exists > 0) {
            // 业务唯一性校验先兜一层；真实生成产物由 DB 唯一索引最终兜底
            throw new DuplicateKeyException("唯一键冲突：table_name=" + tableName + " 已存在");
        }
        GenTable entity = new GenTable();
        applyWhitelist(entity, fields);
        // gen_table.class_name 是 NOT NULL 无默认值：能力包自动补全，避免调用方漏字段整行失败
        if (entity.getClassName() == null || entity.getClassName().isBlank()) {
            entity.setClassName(toCamel(tableName));
        }
        mapper.insert(entity);
        return entity.getId();
    }

    @Override
    public String update(String id, Map<String, Object> fields) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("批量修改必须带 id");
        }
        GenTable exist = mapper.selectById(id);
        if (exist == null) {
            throw new IllegalArgumentException("记录不存在：" + id);
        }
        // V9.33 乐观锁用 update_time 做 CAS：不改实体、不新加列，
        // 避免契约测试用的 H2 实例因缺列全表 500（@Version 会让所有 SELECT 带上该列）。
        // 同时用 LambdaUpdateWrapper 显式 set，绕开 projectId 的 FieldStrategy.IGNORED 副作用。
        LambdaUpdateWrapper<GenTable> w = casWrapper(exist);
        applyWhitelist(w, fields);
        w.set(GenTable::getUpdateTime, java.time.LocalDateTime.now());
        // 必须把 projectId 原值塞进 entity：该字段配了 FieldStrategy.IGNORED，
        // 即便 entity 里是 null 也会生成 SET project_id=NULL（坑库 34）。
        GenTable carrier = new GenTable();
        carrier.setProjectId(exist.getProjectId());
        int n = mapper.update(carrier, w);
        if (n == 0) {
            throw new BatchConflictException("乐观锁冲突：id=" + id + " updateTime=" + exist.getUpdateTime());
        }
        return id;
    }

    @Override
    public void delete(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("批量删除必须带 id");
        }
        GenTable exist = mapper.selectById(id);
        if (exist == null) {
            throw new IllegalArgumentException("记录不存在：" + id);
        }
        LambdaUpdateWrapper<GenTable> w = casWrapper(exist);
        w.set(GenTable::getDeleted, 1);
        w.set(GenTable::getUpdateTime, java.time.LocalDateTime.now());
        GenTable carrier = new GenTable();
        carrier.setProjectId(exist.getProjectId());
        int n = mapper.update(carrier, w);
        if (n == 0) {
            throw new BatchConflictException("乐观锁冲突：id=" + id + " updateTime=" + exist.getUpdateTime());
        }
    }

    private LambdaUpdateWrapper<GenTable> casWrapper(GenTable exist) {
        LambdaUpdateWrapper<GenTable> w = new LambdaUpdateWrapper<GenTable>()
                .eq(GenTable::getId, exist.getId())
                .eq(GenTable::getDeleted, 0);
        if (exist.getUpdateTime() == null) {
            w.isNull(GenTable::getUpdateTime);
        } else {
            w.eq(GenTable::getUpdateTime, exist.getUpdateTime());
        }
        return w;
    }

    private void applyWhitelist(LambdaUpdateWrapper<GenTable> w, Map<String, Object> f) {
        if (f.containsKey("tableName")) w.set(GenTable::getTableName, str(f.get("tableName")));
        if (f.containsKey("tableComment")) w.set(GenTable::getTableComment, str(f.get("tableComment")));
        if (f.containsKey("className")) w.set(GenTable::getClassName, str(f.get("className")));
        if (f.containsKey("moduleName")) w.set(GenTable::getModuleName, str(f.get("moduleName")));
        if (f.containsKey("packageName")) w.set(GenTable::getPackageName, str(f.get("packageName")));
        if (f.containsKey("backendPath")) w.set(GenTable::getBackendPath, str(f.get("backendPath")));
        if (f.containsKey("frontendRoot")) w.set(GenTable::getFrontendRoot, str(f.get("frontendRoot")));
        if (f.containsKey("gatewayPrefix")) w.set(GenTable::getGatewayPrefix, str(f.get("gatewayPrefix")));
        if (f.containsKey("author")) w.set(GenTable::getAuthor, str(f.get("author")));
        if (f.containsKey("remark")) w.set(GenTable::getRemark, str(f.get("remark")));
    }

    private void applyWhitelist(GenTable e, Map<String, Object> f) {
        if (f.containsKey("tableName")) e.setTableName(str(f.get("tableName")));
        if (f.containsKey("tableComment")) e.setTableComment(str(f.get("tableComment")));
        if (f.containsKey("className")) e.setClassName(str(f.get("className")));
        if (f.containsKey("moduleName")) e.setModuleName(str(f.get("moduleName")));
        if (f.containsKey("packageName")) e.setPackageName(str(f.get("packageName")));
        if (f.containsKey("backendPath")) e.setBackendPath(str(f.get("backendPath")));
        if (f.containsKey("frontendRoot")) e.setFrontendRoot(str(f.get("frontendRoot")));
        if (f.containsKey("gatewayPrefix")) e.setGatewayPrefix(str(f.get("gatewayPrefix")));
        if (f.containsKey("author")) e.setAuthor(str(f.get("author")));
        if (f.containsKey("remark")) e.setRemark(str(f.get("remark")));
    }

    @Override
    public String summarize(Map<String, Object> fields) {
        if (fields == null || fields.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(256);
        fields.forEach((k, v) -> {
            if (sb.length() > 420) return;
            if (sb.length() > 0) sb.append(',');
            sb.append(k).append('=').append(v == null ? "" : v);
        });
        return sb.length() > 480 ? sb.substring(0, 480) : sb.toString();
    }

    private static String str(Object v) {
        return v == null ? "" : String.valueOf(v).trim();
    }

    private static String toCamel(String tableName) {
        StringBuilder sb = new StringBuilder();
        for (String part : tableName.split("[_\\-]")) {
            if (part.isEmpty()) continue;
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.toString();
    }
}
