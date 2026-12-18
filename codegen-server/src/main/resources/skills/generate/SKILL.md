---
name: codegen-generate
description: 调用 12 步流水线生成前后端工程，支持开关裁剪与领域化建表。用户说"生成代码/跑流水线/一键建系统"时触发。
---

# 生成技能包

驱动 12 步流水线把表配置生成成可编译可运行的前后端工程。

## 何时使用
- 表与开关已配置好，需要生成工程。
- 需要按项目默认开关裁剪产物。

## 流程
1. 确认 12 步顺序：model → db → ai_recommend → seed → scaffold → gen → package_backend → deploy_backend → package_frontend → package_mobile → deploy_frontend → health。
2. 校验表开关、路径回落链（表级 → 系统 → 全局）。
3. 跑流水线，每步状态落库并推 SSE。
4. 任一步失败停整线，保留现场供排查。

## 护栏
- 写盘三件套：batchNo 备份 + marker 合并 + 台账回滚。
- 编译自检不过不落盘；预览路径集合必须与落盘路径集合一致。
- 不改流水线步骤顺序。

## 产出
- 生成工程 + `gen_pipeline_step` 状态 + 产物台账。
