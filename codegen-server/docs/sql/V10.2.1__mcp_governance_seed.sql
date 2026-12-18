-- V10.2 种子：7 个真实 MCP 工具的安全策略（雪花ID 手工指定，避开业务区间）
-- 分级口径：只读查询=READ / 写规格=WRITE / 建库·部署·外发=DANGEROUS 且需确认
INSERT INTO `gen_mcp_tool_policy` (`id`,`tool_name`,`display_name`,`risk_level`,`whitelist_enabled`,`need_confirm`,`danger_types`,`remark`) VALUES
(9002001,'codegen_spec_save','保存 SDD 规格工件','WRITE',1,0,'','写规格工件，非高危，白名单内直接放行'),
(9002002,'codegen_spec_confirm','确认 SDD 规格工件','WRITE',1,0,'','确认是不可逆工件状态变更，但仍属规格域写操作'),
(9002003,'codegen_converge_run','执行 Converge 对账','READ',1,0,'','只读对账，产出报告不改数据'),
(9002004,'codegen_pipeline_run','启动生成流水线','DANGEROUS',1,1,'DB_CREATE,DEPLOY','会建库建表并部署，必须人工确认'),
(9002005,'codegen_pipeline_status','查询流水线状态','READ',1,0,'','只读查询'),
(9002006,'codegen_workbench_run','启动工作台8阶段编排','DANGEROUS',1,1,'DB_CREATE,DEPLOY,NETWORK','含自动批准与网络访问，必须人工确认'),
(9002007,'codegen_workbench_status','查询工作台运行详情','READ',1,0,'','只读查询');
