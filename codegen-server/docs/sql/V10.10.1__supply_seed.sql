-- V10.10 供应链种子：一条历史演示扫描台账（细节 findings 由接口扫描产出，种子仅提供总览基线）
-- 漏洞库在 SupplyVulnDB 常量中内置（log4j-core/CVE-2021-44228 等），不落库，符合 N3 无商业扫描服务。
INSERT INTO gen_supply_gate (id, project_id, project_name, component_cnt, sbom_id, vuln_critical, vuln_high, vuln_warn, secret_hits, waived_count, verdict, findings_json)
VALUES
(9401001, 1, '订单系统-基线扫描', 12, 0, 0, 0, 1, 0, 0, 'WARN',
 '[{"type":"VULN","name":"commons-collections","severity":"MEDIUM","cve":"CVE-2015-7501","location":"pom.xml:28","title":"CommonsCollections 反序列化","status":"OPEN"}]')
ON DUPLICATE KEY UPDATE vuln_warn=VALUES(vuln_warn), verdict=VALUES(verdict), findings_json=VALUES(findings_json);
