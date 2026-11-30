package com.codegen.dto;

import lombok.Data;

import java.util.List;

/** 引擎执行入参（Service 层组装，幂等/限流校验通过后调用） */
@Data
public class BatchCommand {
    private String bizType;
    private String operation;
    private String mode;
    private String batchNo;
    private String requestBy;
    private List<BatchRowDTO> rows;
}
