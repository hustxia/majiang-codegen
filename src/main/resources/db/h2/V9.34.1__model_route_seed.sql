-- H2 MODE=MySQL 版本（demo 模式用），由 convert_sql_to_h2.py 自动生成
-- 原始脚本: docs/sql/V9.34.1__model_route_seed.sql
-- 转换记录:

INSERT IGNORE INTO gen_model_provider
(id,provider_code,provider_name,provider_type,base_url,model_name,api_key,timeout_seconds,
 price_input_per_k,price_output_per_k,priority,health_status,last_check_time,enabled,
 deleted,create_by,create_time,update_by,update_time)
VALUES
 (9701,'local-ollama','本地 Ollama（纯CPU）','LOCAL','http://127.0.0.1:11434/v1','qwen2.5-coder:7b','ollama',
  600,0.000000,0.000000,10,'HEALTHY','2026-12-01 09:00:00',1,0,1,'2026-12-01 09:00:00',1,'2026-12-01 09:00:00'),
 (9702,'cloud-openai','云端 OpenAI 兼容','CLOUD','https://api.example.com/v1','gpt-4o-mini','sk-placeholder',
  60,0.150000,0.600000,50,'HEALTHY','2026-12-01 09:00:00',1,0,1,'2026-12-01 09:00:00',1,'2026-12-01 09:00:00');

INSERT IGNORE INTO gen_model_route_policy
(id,project_id,mode,is_sensitive,primary_provider,fallback_provider,daily_token_budget,enabled,
 deleted,create_by,create_time,update_by,update_time)
VALUES
 (9701,1,'LOCAL_ONLY',1,'local-ollama',NULL,0,1,0,1,'2026-12-01 09:00:00',1,'2026-12-01 09:00:00'),
 (9702,2,'AUTO',0,'cloud-openai','local-ollama',100000,1,0,1,'2026-12-01 09:00:00',1,'2026-12-01 09:00:00');

INSERT IGNORE INTO gen_model_route_log
(id,project_id,task_type,selected_provider,provider_type,candidates,fallback_from,
 prompt_tokens,completion_tokens,token_estimated,cost,outbound,success,latency_ms,budget_exceeded,overridden,
 deleted,create_by,create_time,update_by,update_time)
VALUES
 (97001,1,'modeling','local-ollama','LOCAL','sensitive_filter:only LOCAL;health:local=UP;selected:local-ollama',NULL,
  3200,1800,0,0.000000,0,1,186000,0,0,0,1,'2026-12-01 08:10:00',1,'2026-12-01 08:13:06'),
 (97002,1,'modules','local-ollama','LOCAL','sensitive_filter:only LOCAL;health:local=UP;selected:local-ollama',NULL,
  1500,900,0,0.000000,0,1,94000,0,0,0,1,'2026-12-01 08:15:00',1,'2026-12-01 08:16:34'),
 (97003,2,'modeling','cloud-openai','CLOUD','mode:AUTO;health:cloud=UP;priority:cloud=50<local=10;selected:cloud-openai',NULL,
  2800,1600,0,1.380000,1,1,8200,0,0,0,1,'2026-12-01 08:20:00',1,'2026-12-01 08:20:08'),
 (97004,2,'modules','cloud-openai','CLOUD','mode:AUTO;health:cloud=UP;selected:cloud-openai',NULL,
  1200,600,0,0.540000,1,1,5100,0,0,0,1,'2026-12-01 08:25:00',1,'2026-12-01 08:25:05'),
 (97005,2,'seed','local-ollama','LOCAL','mode:AUTO;health:cloud=DOWN;fallback:cloud->local;selected:local-ollama','cloud-openai',
  2400,700,1,0.000000,0,1,142000,0,0,0,1,'2026-12-01 08:30:00',1,'2026-12-01 08:32:22'),
 (97006,1,'modeling','local-ollama','LOCAL','sensitive_filter:only LOCAL;selected:local-ollama',NULL,
  3000,0,1,0.000000,0,0,60000,0,0,0,1,'2026-12-01 08:35:00',1,'2026-12-01 08:36:00'),
 (97007,2,'modeling','local-ollama','LOCAL','mode:AUTO;budget:exceeded=100000;skip CLOUD;selected:local-ollama',NULL,
  2000,600,1,0.000000,0,1,98000,1,0,0,1,'2026-12-01 08:40:00',1,'2026-12-01 08:41:38'),
 (97008,2,'seed','cloud-openai','CLOUD','mode:AUTO;health:cloud=UP;selected:cloud-openai',NULL,
  900,300,1,0.315000,1,1,4300,0,0,0,1,'2026-12-01 08:45:00',1,'2026-12-01 08:45:04'),
 (97009,1,'modules','local-ollama','LOCAL','sensitive_filter:only LOCAL;policyOverride:CLOUD_ONLY->LOCAL_ONLY;selected:local-ollama',NULL,
  1100,500,0,0.000000,0,1,71000,0,0,1,1,'2026-12-01 08:50:00',1,'2026-12-01 08:51:11'),
 (97010,2,'modules','local-ollama','LOCAL','offline:all CLOUD down;fallback:cloud->local;selected:local-ollama','cloud-openai',
  1300,450,1,0.000000,0,1,88000,0,0,0,1,'2026-12-01 08:55:00',1,'2026-12-01 08:56:28');
