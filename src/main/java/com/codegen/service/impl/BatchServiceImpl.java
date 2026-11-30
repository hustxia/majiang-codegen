package com.codegen.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.exception.BusinessException;
import com.codegen.config.BatchProperties;
import com.codegen.dto.BatchCommand;
import com.codegen.dto.BatchCreateDTO;
import com.codegen.dto.BatchDeleteDTO;
import com.codegen.dto.BatchImportCommitDTO;
import com.codegen.dto.BatchImportPreviewDTO;
import com.codegen.dto.BatchPageDTO;
import com.codegen.dto.BatchRowDTO;
import com.codegen.entity.GenBatchIdempotency;
import com.codegen.entity.GenBatchItem;
import com.codegen.entity.GenBatchJob;
import com.codegen.mapper.GenBatchIdempotencyMapper;
import com.codegen.mapper.GenBatchItemMapper;
import com.codegen.mapper.GenBatchJobMapper;
import com.codegen.service.BatchExecutor;
import com.codegen.service.BatchService;
import com.codegen.support.BatchNoGenerator;
import com.codegen.support.SlidingWindowLimiter;
import com.codegen.vo.BatchImportPreviewVO;
import com.codegen.vo.BatchItemVO;
import com.codegen.vo.BatchJobVO;
import com.codegen.vo.BatchOverviewVO;
import com.codegen.vo.BatchProgressVO;
import com.codegen.vo.BatchSubmitVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** V9.33 批量能力包服务：幂等 / 限流 / CSV 三段式 / 台账与进度 */
@Slf4j
@Service
public class BatchServiceImpl implements BatchService {

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final BatchExecutor executor;
    private final GenBatchJobMapper jobMapper;
    private final GenBatchItemMapper itemMapper;
    private final GenBatchIdempotencyMapper idemMapper;
    private final BatchProperties props;
    private final SlidingWindowLimiter limiter = new SlidingWindowLimiter();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public BatchServiceImpl(BatchExecutor executor, GenBatchJobMapper jobMapper,
                            GenBatchItemMapper itemMapper, GenBatchIdempotencyMapper idemMapper,
                            BatchProperties props) {
        this.executor = executor;
        this.jobMapper = jobMapper;
        this.itemMapper = itemMapper;
        this.idemMapper = idemMapper;
        this.props = props;
    }

    @Override
    public BatchSubmitVO create(BatchCreateDTO dto) {
        return submit(dto.getBizType(), "CREATE", dto.getMode(), dto.getIdempotencyKey(), dto.getRows(), "admin");
    }

    @Override
    public BatchSubmitVO update(BatchCreateDTO dto) {
        return submit(dto.getBizType(), "UPDATE", dto.getMode(), dto.getIdempotencyKey(), dto.getRows(), "admin");
    }

    @Override
    public BatchSubmitVO delete(BatchDeleteDTO dto) {
        List<BatchRowDTO> rows = (dto.getIds() == null ? List.<String>of() : dto.getIds()).stream()
                .map(id -> {
                    BatchRowDTO r = new BatchRowDTO();
                    r.setId(id);
                    r.setFields(Map.of());
                    return r;
                }).collect(Collectors.toList());
        return submit(dto.getBizType(), "DELETE", dto.getMode(), dto.getIdempotencyKey(), rows, "admin");
    }

    private BatchSubmitVO submit(String bizType, String operation, String mode,
                                 String key, List<BatchRowDTO> rows, String operator) {
        if (key == null || key.isBlank()) {
            throw new BusinessException(400, "idempotencyKey 必填");
        }
        if (rows == null || rows.isEmpty()) {
            throw new BusinessException(400, "批量行不能为空");
        }
        // 入口限流：超限不进线程池
        if (!limiter.tryAcquire("batch:" + operator, props.getRateLimit().getBatchesPerMinute(), 60_000L)) {
            throw new BusinessException(429, "提交过于频繁，请稍后重试");
        }
        String fingerprint = fingerprint(bizType, operation, rows);
        String batchNo = guard(key, fingerprint);
        if (batchNo != null) {
            BatchSubmitVO replay = new BatchSubmitVO();
            replay.setBatchNo(batchNo);
            replay.setTotalRows(rows.size());
            replay.setMode(mode == null ? GenBatchJob.MODE_SHARD : mode);
            replay.setReplay(true);
            return replay;
        }

        String no = BatchNoGenerator.next();
        GenBatchIdempotency idem = new GenBatchIdempotency();
        idem.setIdempotencyKey(key);
        idem.setFingerprint(fingerprint);
        idem.setBatchNo(no);
        idem.setStatus("PROCESSING");
        idemMapper.insert(idem);

        BatchCommand cmd = new BatchCommand();
        cmd.setBizType(bizType);
        cmd.setOperation(operation);
        cmd.setMode(mode == null ? GenBatchJob.MODE_SHARD : mode);
        cmd.setBatchNo(no);
        cmd.setRequestBy(operator);
        cmd.setRows(rows);
        GenBatchJob job = executor.execute(cmd);

        idem.setStatus(job.getStatus());
        idem.setResponseJson("{\"batchNo\":\"" + no + "\",\"ok\":" + job.getOkRows()
                + ",\"failed\":" + job.getFailRows() + "}");
        idemMapper.updateById(idem);

        BatchSubmitVO vo = new BatchSubmitVO();
        vo.setBatchNo(no);
        vo.setTotalRows(rows.size());
        vo.setMode(cmd.getMode());
        vo.setReplay(false);
        return vo;
    }

    /** @return 非 null = 回放的 batchNo；null = 首次提交，继续往下走 */
    private String guard(String key, String fingerprint) {
        List<GenBatchIdempotency> exists = idemMapper.selectByKey(key);
        if (!exists.isEmpty()) {
            GenBatchIdempotency same = exists.stream()
                    .filter(e -> fingerprint.equals(e.getFingerprint())).findFirst().orElse(null);
            if (same == null) {
                throw new BusinessException(409, "同幂等键不同内容，拒绝静默复用：key=" + key);
            }
            return same.getBatchNo();
        }
        return null;
    }

    @Override
    public BatchImportPreviewVO preview(BatchImportPreviewDTO dto) {
        if (dto.getContent() == null || dto.getContent().isBlank()) {
            throw new BusinessException(400, "CSV 内容不能为空");
        }
        List<List<String>> table = parseCsv(dto.getContent());
        if (table.isEmpty()) {
            throw new BusinessException(400, "CSV 没有表头");
        }
        List<String> headers = table.get(0);
        List<Map<String, String>> rows = new ArrayList<>();
        List<BatchItemVO> errors = new ArrayList<>();
        for (int i = 1; i < table.size(); i++) {
            List<String> cells = table.get(i);
            Map<String, String> row = new LinkedHashMap<>();
            for (int c = 0; c < headers.size(); c++) {
                row.put(headers.get(c), c < cells.size() ? cells.get(c) : "");
            }
            rows.add(row);
            String tableName = row.getOrDefault("tableName", "");
            if (tableName.isBlank()) {
                BatchItemVO err = new BatchItemVO();
                err.setRowNo(i + 1);
                err.setFailReason("tableName 必填");
                err.setStatus(GenBatchItem.STATUS_FAILED);
                errors.add(err);
            }
        }
        BatchImportPreviewVO vo = new BatchImportPreviewVO();
        vo.setFileName(dto.getFileName());
        vo.setHeaders(headers);
        vo.setRows(rows.size() > 1000 ? rows.subList(0, 1000) : rows);
        vo.setValidRows(rows.size() - errors.size());
        vo.setErrorRows(errors.size());
        vo.setErrors(errors);
        vo.setPreviewToken(fingerprint(dto.getBizType(), "IMPORT", rows));
        return vo;
    }

    @Override
    public BatchSubmitVO commit(BatchImportCommitDTO dto) {
        if (dto.getRows() == null || dto.getRows().isEmpty()) {
            throw new BusinessException(400, "没有可提交的导入行");
        }
        if (dto.getBatchNo() == null || dto.getBatchNo().isBlank()) {
            throw new BusinessException(400, "batchNo 必填");
        }
        List<BatchRowDTO> rows = new ArrayList<>();
        int i = 1;
        for (Map<String, String> raw : dto.getRows()) {
            Map<String, Object> fields = new LinkedHashMap<>();
            raw.forEach((k, v) -> {
                String field = dto.getHeaderMap() == null ? k : dto.getHeaderMap().getOrDefault(k, k);
                if (field != null && !field.isBlank()) {
                    fields.put(field, v);
                }
            });
            BatchRowDTO row = new BatchRowDTO();
            row.setRowNo(i++);
            row.setFields(fields);
            rows.add(row);
        }
        // 导入提交复用同一套幂等键：批号本身作为 key，确保重复提交只入库一次
        BatchSubmitVO vo = submit(dto.getBizType(), "IMPORT", dto.getMode(), dto.getBatchNo(), rows, "admin");
        return vo;
    }

    @Override
    public String template(String bizType) {
        return "tableName,tableComment,className,moduleName\n"
                + "# 第1行是表头，请勿删除；tableName 必填且在本项目内唯一\n"
                + "# 示例：school_student,学生档案,SchoolStudent,school\n";
    }

    @Override
    public BatchProgressVO progress(String batchNo) {
        GenBatchJob job = jobMapper.selectOne(new LambdaQueryWrapper<GenBatchJob>()
                .eq(GenBatchJob::getBatchNo, batchNo).eq(GenBatchJob::getDeleted, 0));
        if (job == null) {
            throw new BusinessException(404, "批次不存在：" + batchNo);
        }
        Long failItems = itemMapper.selectCount(new LambdaQueryWrapper<GenBatchItem>()
                .eq(GenBatchItem::getBatchNo, batchNo)
                .eq(GenBatchItem::getStatus, GenBatchItem.STATUS_FAILED)
                .eq(GenBatchItem::getDeleted, 0));
        BatchProgressVO vo = new BatchProgressVO();
        vo.setBatchNo(job.getBatchNo());
        vo.setStatus(job.getStatus());
        vo.setTotalRows(job.getTotalRows());
        vo.setOkRows(job.getOkRows());
        vo.setFailRows(job.getFailRows());
        vo.setTotalShards(job.getTotalShards());
        vo.setDoneShards(job.getDoneShards());
        vo.setFailItemCount(failItems == null ? 0 : failItems.intValue());
        vo.setHasMore((failItems == null ? 0 : failItems) > 1000);
        return vo;
    }

    @Override
    public Page<BatchItemVO> items(BatchPageDTO dto) {
        LambdaQueryWrapper<GenBatchItem> q = new LambdaQueryWrapper<GenBatchItem>()
                .eq(hasText(dto.getBatchNo()), GenBatchItem::getBatchNo, dto.getBatchNo())
                .eq(hasText(dto.getStatus()), GenBatchItem::getStatus, dto.getStatus())
                .eq(GenBatchItem::getDeleted, 0)
                .orderByAsc(GenBatchItem::getRowNo);
        Page<GenBatchItem> page = itemMapper.selectPage(new Page<>(dto.getPageNum(), dto.getPageSize()), q);
        Page<BatchItemVO> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream().map(e -> {
            BatchItemVO vo = new BatchItemVO();
            BeanUtils.copyProperties(e, vo, "id");
            vo.setId(e.getId() == null ? null : String.valueOf(e.getId()));
            return vo;
        }).collect(Collectors.toList()));
        return out;
    }

    @Override
    public Page<BatchJobVO> page(BatchPageDTO dto) {
        LambdaQueryWrapper<GenBatchJob> q = new LambdaQueryWrapper<GenBatchJob>()
                .eq(hasText(dto.getBizType()), GenBatchJob::getBizType, dto.getBizType())
                .eq(hasText(dto.getOperation()), GenBatchJob::getOperation, dto.getOperation())
                .eq(hasText(dto.getStatus()), GenBatchJob::getStatus, dto.getStatus())
                .like(hasText(dto.getBatchNo()), GenBatchJob::getBatchNo, dto.getBatchNo())
                .eq(GenBatchJob::getDeleted, 0)
                .orderByDesc(GenBatchJob::getCreateTime);
        Page<GenBatchJob> page = jobMapper.selectPage(new Page<>(dto.getPageNum(), dto.getPageSize()), q);
        Page<BatchJobVO> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream().map(e -> {
            BatchJobVO vo = new BatchJobVO();
            BeanUtils.copyProperties(e, vo, "id", "startTime", "endTime");
            vo.setId(e.getId() == null ? null : String.valueOf(e.getId()));
            vo.setStartTime(fmt(e.getStartTime()));
            vo.setEndTime(fmt(e.getEndTime()));
            return vo;
        }).collect(Collectors.toList()));
        return out;
    }

    @Override
    public BatchOverviewVO overview() {
        BatchOverviewVO vo = new BatchOverviewVO();
        vo.setTotal(count(null));
        vo.setSuccess(count(GenBatchJob.STATUS_SUCCESS));
        vo.setPartial(count(GenBatchJob.STATUS_PARTIAL));
        vo.setRunning(count(GenBatchJob.STATUS_RUNNING));
        List<GenBatchJob> all = jobMapper.selectList(new LambdaQueryWrapper<GenBatchJob>()
                .eq(GenBatchJob::getDeleted, 0));
        vo.setFailedRows(all.stream().mapToLong(j -> j.getFailRows() == null ? 0 : j.getFailRows()).sum());
        return vo;
    }

    private Long count(String status) {
        Long n = jobMapper.selectCount(new LambdaQueryWrapper<GenBatchJob>()
                .eq(GenBatchJob::getDeleted, 0)
                .eq(status != null, GenBatchJob::getStatus, status));
        return n == null ? 0L : n;
    }

    /** 指纹：用户 + 接口 + 内容 hash，同键不同指纹必须 409 */
    private String fingerprint(String bizType, String operation, Object content) {
        try {
            String json = objectMapper.writeValueAsString(content);
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest((bizType + "|" + operation + "|" + json).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.substring(0, 32);
        } catch (Exception e) {
            throw new IllegalStateException("计算请求指纹失败", e);
        }
    }

    /** CSV 解析：支持 BOM、引号包裹、"" 转义、CRLF */
    private List<List<String>> parseCsv(String content) {
        String text = content.startsWith("\uFEFF") ? content.substring(1) : content;
        List<List<String>> out = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        cell.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    cell.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                row.add(cell.toString().trim());
                cell.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') i++;
                row.add(cell.toString().trim());
                cell.setLength(0);
                if (row.stream().anyMatch(s -> !s.isBlank())) out.add(row);
                row = new ArrayList<>();
            } else {
                cell.append(c);
            }
        }
        row.add(cell.toString().trim());
        if (row.stream().anyMatch(s -> !s.isBlank())) out.add(row);
        return out;
    }

    /** 前端下拉的"全部"传空串，不能当成有效筛选条件（否则 status='' 查成 0 行） */
    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }

    private static String fmt(LocalDateTime t) {
        return t == null ? null : t.format(DTF);
    }
}
