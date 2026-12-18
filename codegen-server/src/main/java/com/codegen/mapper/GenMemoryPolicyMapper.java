package com.codegen.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.codegen.entity.GenMemoryPolicy;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 记忆写入白名单策略 Mapper（V10.6） */
@Mapper
public interface GenMemoryPolicyMapper extends BaseMapper<GenMemoryPolicy> {

    /**
     * 物理删除项目级覆盖行（恢复全局判定）。
     * 用物理删除而非 @TableLogic 软删：唯一键 (project_id, source_type, deleted) 下，
     * 同一来源反复「覆盖 → 恢复」会产生多条 deleted=1 的行而撞唯一键。
     */
    @Delete("DELETE FROM gen_memory_policy WHERE project_id = #{projectId} AND source_type = #{sourceType}")
    int hardDeleteOverride(@Param("projectId") Long projectId, @Param("sourceType") String sourceType);
}
