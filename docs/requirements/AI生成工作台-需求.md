# AI 生成工作台 需求

> 版本：V9.35　里程碑：V7.30 M3.3（第 10 期，规划真源《代码生成器三版本规划-日期版.md》）
> UI 真源：《代码生成器10期-完整UI效果图.html》屏 1（Dashboard）/ 屏 12（全流程编排）/ 屏 13（团队协作）
> 日期：2026-12-01

## 一、背景与目标

第 1–9 期已各自落地为独立能力（工件链、护栏、门禁、后处理、巡检、记忆、路由），但能力之间靠人工跳页串联。本期把它们收拢为一个**编排工作台**：

1. **全流程编排**：spec → 护栏 → 生成 → 后处理 → 门禁 → 巡检 → 对账 → 签名，一条流水线可视化推进；
2. **3 个人工卡点**：护栏确认（卡点 1）、门禁复核（卡点 2）、验收签名（卡点 3），卡点处暂停等待人工，签名记录留痕；
3. **团队协作**：评审评论（行级引用 + @人）+ 一键回发 Agent + 成员角色；
4. **Dashboard**：工作台总入口，统计卡 + 最近运行 + 资产健康（每个数字都来自真实表）；
5. **License**：企业版授权（到期日 + 席位），侧栏展示授权信息。

**不做**（范围控制）：WebSocket 实时推送（用轮询）、席位超卖计费、Agent 自动改代码（回发只生成反馈记录与提示文案）、跨项目资源调度。

## 二、功能点

| 编号 | 功能点 | 一句话 |
|---|---|---|
| F-01 | 创建编排运行 | 选项目 + 名称 + 表清单（可选）+ 关联流水线（可选）+ 关联 SPEC（可选），自动生成 8 步阶段明细 |
| F-02 | 推进引擎 | advance() 按顺序执行自动阶段，遇人工卡点停 WAIT_HUMAN；单步推进可重试 |
| F-03 | 护栏卡点（人工 1） | 调 GuardrailService.evaluate，有 BLOCK 时停在 WAIT_GUARD，人工确认/跳过后放行 |
| F-04 | 门禁卡点（人工 2） | 调 QualityGateService.run，跑完必停 WAIT_GATE 人工复核（放行需填备注） |
| F-05 | 签名卡点（人工 3） | 巡检全 PASS 后停 WAIT_SIGN，复用 InspectService.sign 落签名留痕 |
| F-06 | 运行视图页 | 8 步可视化（状态/耗时/引用产物 id）+ 实时日志摘要 + 卡点操作按钮 |
| F-07 | 评审评论 | 行级引用文件+片段、@人、状态 OPEN/SENT/RESOLVED；回发 Agent 汇总生成反馈记录 |
| F-08 | 团队成员 | 成员 + 角色（OWNER/REVIEWER/DEV）+ 权限摘要，列表可维护 |
| F-09 | Dashboard | 4 统计卡（累计系统数/流水线成功率/门禁一次通过率/复用率）+ 最近运行 5 条 + 资产健康 5 行 |
| F-10 | License | 录入激活（key + 席位 + 到期日）、当前授权展示、过期/席位判定 |

## 三、边界与异常

- **卡点顺序强制**：未到卡点状态时调卡点接口 400，msg 带当前状态（沿用 V9.30 assertTransition 口径）；
- **终态禁改**：SUCCESS/FAILED/STOPPED 后 advance/卡点操作一律 400；
- **复用唯一实现**：门禁/巡检/签名/护栏/对账/工件全部转发既有 Service，编排层只做状态机与粘合，不重写业务（对齐 ReleaseChainServiceImpl 先例）；
- **生成阶段**：编排层不自己跑代码生成——关联了 pipeline 就读其最新状态落 PASS/FAIL，未关联标记 SKIPPED（"未关联流水线"），避免在编排里复刻 V5.0 执行引擎；
- **巡检阶段**：复用 InspectService.createTask/run，需要 baseUrl；运行表存 inspect 参数 JSON；
- **对账阶段**：依赖 CONFIRMED 的 SPEC；无 SPEC 时 SKIPPED 并回显原因；
- **License**：key 唯一；过期（expires_at < today）标记 EXPIRED；激活新 license 覆盖当前 ACTIVE（留历史行）；
- **审计列**：所有新表含 id/create_by/create_time/update_by/update_time/deleted（坑库 N+13 教训）；
- **保留字**：实体字段名避开 MySQL8 保留字，列名与字段名同名（坑库 N+21 教训）；
- **Long 字符串化**：所有 id 字段下发为字符串。

## 四、验收标准（可勾选）

- [ ] 创建运行后 8 条 stage 自动生成，顺序与屏 12 一致
- [ ] advance 能把无 BLOCK 的链一路推进到 WAIT_SIGN，签名后 SUCCESS
- [ ] 护栏命中 BLOCK 时停在 WAIT_GUARD；确认后继续
- [ ] 门禁跑完必停 WAIT_GATE；不放行无法进巡检
- [ ] 巡检有失败页时不进 WAIT_SIGN（沿用 V9.30 语义）
- [ ] REJECT/驳回路径可从任意未签名态走通（坑库 N+15 教训：最该驳回的链必须有出口）
- [ ] 终态禁改；卡点顺序错误返回 400 + 当前状态
- [ ] 评审评论可回发 Agent（状态转 SENT，生成 agent_reply 摘要）
- [ ] Dashboard 四卡数字与底表 COUNT 一致；资产健康五行各有真实来源
- [ ] License 过期后 Dashboard/侧栏显示 EXPIRED 提示
- [ ] 单测 ≥6 项全绿；接口冒烟 ≥15 断言全过；UI CDP 巡检 console 零 error
