---
name: codegen-schema
description: 根据表清单生成符合三段式字段规范的 DDL，含审计列与保留字扫描。用户说"生成表结构/建表DDL/设计数据表"时触发。
---

# 建表技能包

把已确认的模型转成可执行 DDL，统一字段规范，扫描保留字。

## 何时使用
- 已有结构化模型，进入物理建模。
- 需要生成 MySQL DDL 供 ddl-preview 预览。

## 流程
1. 读 `model.json` 的 tables。
2. 每表必带 `id/deleted/create_by/create_time/update_by/update_time` 六个标准列。
3. 字段统一 `utf8mb4`、小写下划线命名、金额用 `bigint` 分。
4. 扫描 SQL 保留字命中则给出替代名。
5. 输出 `schema.sql`（只含 CREATE TABLE / ADD COLUMN）。

## 护栏
- 不改已有列语义；如需改列，单独说明并等人工确认。
- 保留字扫描结果写入报告，不静默改名。

## 产出
- `schema.sql` + `reserved-word-report.md`。
