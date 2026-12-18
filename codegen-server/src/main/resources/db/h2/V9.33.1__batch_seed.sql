-- H2 MODE=MySQL 版本（demo 模式用），由 convert_sql_to_h2.py 自动生成
-- 原始脚本: docs/sql/V9.33.1__batch_seed.sql
-- 转换记录:

INSERT IGNORE INTO gen_batch_job
(id,batch_no,biz_type,operation,mode,status,total_rows,ok_rows,fail_rows,total_shards,done_shards,
 idempotency_key,fingerprint,request_by,start_time,end_time,fail_summary,deleted,create_by,create_time,update_by,update_time)
VALUES
 (9601,'B202611301500000001A1B2','gen_table','CREATE','SHARD','SUCCESS',5,5,0,1,1,
  'seed-create-001','fp-seed-create-001','admin','2026-11-30 15:00:00','2026-11-30 15:00:03',NULL,0,1,'2026-11-30 15:00:00',1,'2026-11-30 15:00:03'),
 (9602,'B202611301505000002C3D4','gen_table','UPDATE','SHARD','PARTIAL',3,2,1,1,1,
  'seed-update-001','fp-seed-update-001','admin','2026-11-30 15:05:00','2026-11-30 15:05:02',
  '第3行唯一键冲突：table_name=sys_user 已存在',0,1,'2026-11-30 15:05:00',1,'2026-11-30 15:05:02'),
 (9603,'B202611301510000003E5F6','gen_table','IMPORT','SHARD','RUNNING',4,2,0,1,0,
  'seed-import-001','fp-seed-import-001','admin','2026-11-30 15:10:00',NULL,NULL,0,1,'2026-11-30 15:10:00',NULL,NULL);

INSERT IGNORE INTO gen_batch_item
(id,batch_no,row_no,biz_id,operation,status,fail_reason,raw_json,result_id,deleted,create_by,create_time,update_by,update_time)
VALUES
 (96011,'B202611301500000001A1B2',1,NULL,'CREATE','SUCCESS',NULL,'{"tableName":"school_student","tableComment":"学生档案"}','9600001',0,1,'2026-11-30 15:00:01',1,'2026-11-30 15:00:01'),
 (96012,'B202611301500000001A1B2',2,NULL,'CREATE','SUCCESS',NULL,'{"tableName":"school_class","tableComment":"班级信息"}','9600002',0,1,'2026-11-30 15:00:01',1,'2026-11-30 15:00:01'),
 (96013,'B202611301500000001A1B2',3,NULL,'CREATE','SUCCESS',NULL,'{"tableName":"school_teacher","tableComment":"教师信息"}','9600003',0,1,'2026-11-30 15:00:02',1,'2026-11-30 15:00:02'),
 (96014,'B202611301500000001A1B2',4,NULL,'CREATE','SUCCESS',NULL,'{"tableName":"school_score","tableComment":"成绩记录"}','9600004',0,1,'2026-11-30 15:00:02',1,'2026-11-30 15:00:02'),
 (96015,'B202611301500000001A1B2',5,NULL,'CREATE','SUCCESS',NULL,'{"tableName":"school_course","tableComment":"课程信息"}','9600005',0,1,'2026-11-30 15:00:03',1,'2026-11-30 15:00:03'),
 (96021,'B202611301505000002C3D4',1,'9001','UPDATE','SUCCESS',NULL,'{"tableComment":"系统用户（已改）"}','9001',0,1,'2026-11-30 15:05:01',1,'2026-11-30 15:05:01'),
 (96022,'B202611301505000002C3D4',2,'9002','UPDATE','SUCCESS',NULL,'{"tableComment":"系统角色（已改）"}','9002',0,1,'2026-11-30 15:05:01',1,'2026-11-30 15:05:01'),
 (96023,'B202611301505000002C3D4',3,'9003','UPDATE','FAILED','唯一键冲突：table_name=sys_user 已存在','{"tableName":"sys_user","tableComment":"重复表"}',NULL,0,1,'2026-11-30 15:05:02',1,'2026-11-30 15:05:02'),
 (96031,'B202611301510000003E5F6',1,NULL,'IMPORT','SUCCESS',NULL,'{"tableName":"mall_order","tableComment":"商城订单"}','9600011',0,1,'2026-11-30 15:10:01',1,'2026-11-30 15:10:01'),
 (96032,'B202611301510000003E5F6',2,NULL,'IMPORT','SUCCESS',NULL,'{"tableName":"mall_goods","tableComment":"商城商品"}','9600012',0,1,'2026-11-30 15:10:01',1,'2026-11-30 15:10:01');

INSERT IGNORE INTO gen_batch_idempotency
(id,idempotency_key,fingerprint,batch_no,status,response_json,deleted,create_by,create_time,update_by,update_time)
VALUES
 (96001,'seed-create-001','fp-seed-create-001','B202611301500000001A1B2','SUCCESS','{"batchNo":"B202611301500000001A1B2","ok":5,"failed":0}',0,1,'2026-11-30 15:00:00',1,'2026-11-30 15:00:03'),
 (96002,'seed-update-001','fp-seed-update-001','B202611301505000002C3D4','PARTIAL','{"batchNo":"B202611301505000002C3D4","ok":2,"failed":1}',0,1,'2026-11-30 15:05:00',1,'2026-11-30 15:05:02');
