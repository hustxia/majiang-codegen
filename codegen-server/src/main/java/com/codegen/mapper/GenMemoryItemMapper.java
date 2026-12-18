package com.codegen.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.codegen.entity.GenMemoryItem;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 记忆条目 Mapper（V7.30 M3.1；V10.6 增加物理删除，用于「可验证清空」） */
@Mapper
public interface GenMemoryItemMapper extends BaseMapper<GenMemoryItem> {

    /**
     * 物理删除指定项目下的一批记忆（绕过 @TableLogic 软删，确保召回彻底不命中）。
     */
    @Delete("<script>DELETE FROM gen_memory_item WHERE project_id = #{projectId} AND id IN "
            + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    int hardDeleteByIds(@Param("projectId") Long projectId, @Param("ids") List<Long> ids);

    /** 按层物理删除 */
    @Delete("DELETE FROM gen_memory_item WHERE project_id = #{projectId} AND layer = #{layer}")
    int hardDeleteByLayer(@Param("projectId") Long projectId, @Param("layer") String layer);

    /** 按关键字（标题/正文/标签 LIKE pattern）物理删除，pattern 由服务层拼好通配符 */
    @Delete("DELETE FROM gen_memory_item WHERE project_id = #{projectId} "
            + "AND (title LIKE #{pattern} OR content_md LIKE #{pattern} OR tags LIKE #{pattern})")
    int hardDeleteByKeyword(@Param("projectId") Long projectId, @Param("pattern") String pattern);
}
