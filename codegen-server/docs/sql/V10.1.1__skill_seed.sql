-- V10.1 技能包种子数据（六项：建模/建表/生成/ddl-preview/验收/回滚）
INSERT INTO `gen_skill_pack` (`id`,`code`,`name`,`category`,`description`,`version`,`trigger_desc`,`status`,`source`,`file_path`) VALUES
(9001001,'modeling','建模技能包','modeling','把一句话需求转成结构化领域模型与表清单，用于建系统前的规格梳理。','1.0.0','用户说"建一个XX系统/帮我建模"时触发','ACTIVE','classpath','skills/modeling/SKILL.md'),
(9001002,'schema','建表技能包','schema','根据表清单生成符合三段式字段规范的 DDL，含审计列与保留字扫描。','1.0.0','用户说"生成表结构/建表DDL"时触发','ACTIVE','classpath','skills/schema/SKILL.md'),
(9001003,'generate','生成技能包','gen','调用 12 步流水线生成前后端工程，支持开关裁剪与领域化建表。','1.0.0','用户说"生成代码/跑流水线"时触发','ACTIVE','classpath','skills/generate/SKILL.md'),
(9001004,'ddl-preview','DDL 预览技能包','verify','零写库预览 DDL 与影响面，先给人确认再落库。','1.0.0','用户说"预览SQL/先看DDL"时触发','ACTIVE','classpath','skills/ddl-preview/SKILL.md'),
(9001005,'verify','验收技能包','verify','无头浏览器逐页验收生成物，抓 console 错误并做截图视觉回归。','1.0.0','用户说"验收/检查生成页面"时触发','ACTIVE','classpath','skills/verify/SKILL.md'),
(9001006,'rollback','回滚技能包','rollback','按 batchNo 台账一键回滚生成写盘，回退后跑零 diff 断言验证退干净。','1.0.0','用户说"回滚/撤销上次生成"时触发','ACTIVE','classpath','skills/rollback/SKILL.md');
