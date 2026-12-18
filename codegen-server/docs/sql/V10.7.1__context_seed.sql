-- V10.7 规范热注入种子：最新 Web 标准（低 token 摘要），雪花 ID 9101xxx
INSERT INTO gen_spec_snippet (id, snippet_key, title, scene, content, token_cost, priority, enabled, hit_count)
VALUES
(9101001, 'view-transitions', 'View Transitions API', 'FRONTEND',
 '视图切换用 document.startViewTransition(() => updateDOM())，配合 CSS ::view-transition-old/new 做过渡；不支持时降级直接 updateDOM()。', 42, 10, 1, 0),
(9101002, 'popover', 'Popover API', 'FRONTEND',
 '浮层优先用原生 popover：元素加 popover 属性 + popovertarget 触发；自动处理顶层堆叠与 ESC 关闭，避免手写 z-index。', 38, 20, 1, 0),
(9101003, 'dialog', 'Dialog 元素', 'FRONTEND',
 '模态框用 <dialog> + showModal()，自带焦点陷阱与 ::backdrop；关闭用 close()，不要用自定义遮罩层。', 34, 30, 1, 0),
(9101004, 'container-queries', '容器查询', 'FRONTEND',
 '组件响应式用 @container 而非纯媒体查询：父级 container-type: inline-size，子组件 @container (min-width: 400px) 自适应。', 40, 40, 1, 0),
(9101005, 'css-nesting', 'CSS 原生嵌套', 'FRONTEND',
 '现代构建链可直接使用 CSS 原生嵌套 .a { .b {} }，减少预处理器依赖；注意与 postcss 版本兼容。', 28, 50, 1, 0),
(9101006, 'structured-clone', 'structuredClone', 'GENERAL',
 '深拷贝用 structuredClone(obj) 替代 JSON.parse(JSON.stringify())，保留 Date/Map/Set/循环引用；Node17+/现代浏览器原生支持。', 30, 60, 1, 0),
(9101007, 'springboot3-jakarta', 'Spring Boot 3 迁移要点', 'BACKEND',
 'Spring Boot 3 用 jakarta.* 命名空间（非 javax）；Java 17+；校验注解 jakarta.validation；路径匹配默认 PATH_PATTERN_PARSER。', 36, 10, 1, 0),
(9101008, 'mybatis-plus-logic', 'MyBatis-Plus 逻辑删除', 'BACKEND',
 '实体 deleted 字段加 @TableLogic，查询自动加 deleted=0；唯一键需含 deleted 列否则反复删建撞键；物理删除走自定义 @Delete。', 34, 20, 1, 0)
ON DUPLICATE KEY UPDATE title=VALUES(title), content=VALUES(content), token_cost=VALUES(token_cost), priority=VALUES(priority), enabled=VALUES(enabled);
