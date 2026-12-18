package com.codegen.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.codegen.entity.GenAgentRun;
import org.apache.ibatis.annotations.Mapper;

/**
 * 隔离式多 Agent 编排运行台账 Mapper（V10.5）
 */
@Mapper
public interface GenAgentRunMapper extends BaseMapper<GenAgentRun> {
}
