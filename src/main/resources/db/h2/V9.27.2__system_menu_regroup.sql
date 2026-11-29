-- H2 MODE=MySQL 版本（demo 模式用），由 convert_sql_to_h2.py 自动生成
-- 原始脚本: docs/sql/V9.27.2__system_menu_regroup.sql
-- 转换记录:

UPDATE sys_menu SET parent_id = 2000, sort = 4
WHERE path = '/doc' AND parent_id <> 2000;

DELETE FROM sys_menu WHERE path = '/system/dict';

INSERT INTO sys_menu (id, parent_id, name, path, component, perms, type, sort, icon, status, deleted)
VALUES (2050, 2000, '字典配置', '/system/dict', 'system/dict', 'system:dict:list', 2, 5, 'el-icon-collection', 1, 0);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, 3000), (1, 2050);
