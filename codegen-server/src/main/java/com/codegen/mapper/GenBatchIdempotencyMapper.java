package com.codegen.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.codegen.entity.GenBatchIdempotency;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface GenBatchIdempotencyMapper extends BaseMapper<GenBatchIdempotency> {

    /** 按幂等键查全部指纹：同键不同指纹必须 409，不能静默复用旧结果 */
    @Select("SELECT * FROM gen_batch_idempotency WHERE idempotency_key = #{key} AND deleted = 0")
    List<GenBatchIdempotency> selectByKey(@Param("key") String key);
}
