/**
 * publish-growth.mjs —— 增长动作三件套（Topics / Release / npm）
 *
 * 本机无 gh CLI、无 npm 登录态、GitHub SSH 被沙箱拒绝，因此把需要凭证的三步
 * 集中到一个脚本：填入 token 后一次执行，脚本只发 HTTPS 请求，不依赖 SSH。
 *
 * 用法：
 *   GITHUB_TOKEN=ghp_xxx NPM_TOKEN=npm_xxx node scripts/publish-growth.mjs
 *
 * Windows PowerShell：
 *   $env:GITHUB_TOKEN="ghp_xxx"; $env:NPM_TOKEN="npm_xxx"; node scripts/publish-growth.mjs
 *
 * 只做其中一步：node scripts/publish-growth.mjs topics | release | npm | verify
 *
 * token 权限：
 *   GITHUB_TOKEN -> repo 权限（public_repo 足够）用于改 Topics 和发 Release
 *   NPM_TOKEN    -> npm granular token（Read and write / publish）
 */
import { readFileSync } from "node:fs";
import { spawnSync } from "node:child_process";

const GH_TOKEN = process.env.GITHUB_TOKEN ?? "";
const NPM_TOKEN = process.env.NPM_TOKEN ?? "";
const REPO = "hustxia/majiang-codegen";
const API = "https://api.github.com";
const VERSION = "V9.37";

const TOPICS = [
  "agent-harness", "code-review", "evidence-bundle", "deterministic",
  "mcp", "ai-agent", "code-generation", "spring-boot", "vue",
  "developer-tools", "low-code", "scaffolding", "i18n", "mybatis-plus",
  "element-plus", "admin-dashboard", "agent-skills", "ai-tools", "dev-tools", "full-stack",
];

const RELEASE_BODY = `## Harness for AI-generated code

AI 写的代码，你敢直接合吗？这个版本把整套 Harness 装上了：8 阶段编排 + 3 个人工卡点 + 确定性门禁 + 可回放证据链。

### V9.34 ~ V9.39 changelog

- **V9.34** Local model routing with Ollama: \`gen_model_route\` 运行模型路由（OLLAMA / DEEPSEEK / OPENAI）。
- **V9.35** AI generation workbench: \`/gen/workbench\` 8 阶段状态机（Intake → Clarify → Spec → Plan → Model → Build → Verify → Handoff），每阶段工件落库。
- **V9.36** 品牌化：SVG Logo（代码括号 + 金匠锤 + 火花）、登录页/侧边栏/主页横幅/favicon 统一。
- **V9.37** 工作台半自动档：护栏/门禁/签名卡点带 AI 建议；MCP 新增 \`codegen_workbench_run\` / \`codegen_workbench_status\`；SPEC 接入跨会话记忆召回；验收报告 ZIP 导出（run_summary / stages_detail / signature_record）。
- **V9.38** 文档真源修复：version-history.json 补齐到 V9.36（现 V9.39），演示页重资源懒加载。
- **V9.39** 控制台迁移 Vue 3.5 + Vue Router 4 + Vuex 4 + Element Plus 2.8 + Vite 6，移除 Vue CLI/Webpack，构建约 20s。

### V9.37 同时修复（实战演示反向暴露的 6 个生成器真缺陷）

1. 异步编排误判：改用「复用 success 流水线 + 观察者轮询终态续推 + RUNNING 暂停推进」
2. 肥 jar classpath 自检：GEN_SELFCHECK_CLASSPATH + test scope 手工装配
3. 测试模板 SQL 缺 deleted=0 与 Q002 误报措辞
4. SPEC 审计列口径
5. \`vuePage.ftl\` 读 records vs \`toPageData\` 输出 list 的契约错位（兜底 \`list || records\`）
6. \`hasPermi\` 在 Element Plus 固定列克隆表 removeChild 抛错 → try-catch + display:none 兜底

### 只读审查修复（10 项）

业务异常统一 BusinessException(400/404)；inspectJson token/cookie AES-GCM 入库 + 详情脱敏；DDL 幂等守卫；watcher 事务/CAS/生命周期；MCP schema 入参校验；dashboard N+1 消除。

### 验证

- 后端 mvn compile 通过；WorkbenchServiceTest 9/9 + GenMcpServiceTest 6/6
- 全量 758 用例 0 errors（11 个已知模板基线失败与本版本无关）
- 前端 npm run build:prod 通过，8090 演示服务运行
- 全流程演示：campus_club_demo 8 阶段 SUCCESS，签名 3 人日

### 入口

- [在线演示](https://hustxia.github.io/majiang-codegen/)
- [操作文档：全流程演示](https://github.com/hustxia/majiang-codegen/blob/main/docs/operations/%E5%85%A8%E6%B5%81%E7%A8%8B%E6%BC%94%E7%A4%BA-%E6%93%8D%E4%BD%9C%E6%96%87%E6%A1%A3.md)
- [MCP Server](https://github.com/hustxia/majiang-codegen-mcp) — v0.2.0 同步 7 工具

⭐ Saved you a day of CRUD? Star the repo so fewer developers have to write it again.
`;

async function gh(path, init = {}) {
  const res = await fetch(`${API}${path}`, {
    ...init,
    headers: {
      Accept: "application/vnd.github+json",
      Authorization: `Bearer ${GH_TOKEN}`,
      "X-GitHub-Api-Version": "2022-11-28",
      "Content-Type": "application/json",
      ...(init.headers ?? {}),
    },
  });
  const text = await res.text();
  if (!res.ok) throw new Error(`GitHub ${res.status} ${path}: ${text.slice(0, 300)}`);
  return text ? JSON.parse(text) : null;
}

async function updateTopics() {
  const names = TOPICS.filter((t) => t.length >= 2);
  const out = await gh(`/repos/${REPO}/topics`, {
    method: "PUT",
    body: JSON.stringify({ names }),
  });
  console.log("topics updated:", out.names?.length ?? names.length);
}

async function publishRelease() {
  const existing = await gh(`/repos/${REPO}/releases/tags/${VERSION}`).catch(() => null);
  if (existing) {
    console.log(`release ${VERSION} already exists: ${existing.html_url}`);
    return;
  }
  const rel = await gh(`/repos/${REPO}/releases`, {
    method: "POST",
    body: JSON.stringify({
      tag_name: VERSION,
      name: `${VERSION} — Harness for AI-generated code: 8 stages + 3 human gates`,
      body: RELEASE_BODY,
      draft: false,
      prerelease: false,
    }),
  });
  console.log("release published:", rel.html_url);
}

function publishNpm() {
  const pkg = "D:/workspace/xyh-devbranch/majiang-codegen-mcp";
  const result = spawnSync("npm", ["publish", "--access", "public"], {
    cwd: pkg,
    env: { ...process.env, NPM_CONFIG_USERCONFIG: process.env.NPMRC_PATH ?? process.env.NPM_CONFIG_USERCONFIG ?? "" },
    encoding: "utf-8",
  });
  const output = `${result.stdout ?? ""}\n${result.stderr ?? ""}`.trim();
  if (result.status !== 0) throw new Error(`npm publish failed: ${output.slice(-600)}`);
  console.log("npm published:", output.split("\n").slice(-3).join(" | "));
}

async function verify() {
  const info = await (await fetch(`${API}/repos/${REPO}`, { headers: { Accept: "application/vnd.github+json" } })).json();
  const topics = await (await fetch(`${API}/repos/${REPO}/topics`, { headers: { Accept: "application/vnd.github+json" } })).json();
  console.log("pushed_at:", info.pushed_at, "| stars:", info.stargazers_count);
  console.log("topics:", topics.names?.join(", "));
  const registry = await (await fetch("https://registry.npmjs.org/majiang-codegen-mcp/latest")).json();
  console.log("npm latest:", registry.version);
}

const only = process.argv[2];
try {
  if (!GH_TOKEN && only !== "npm" && only !== "verify") throw new Error("缺少 GITHUB_TOKEN");
  if (!NPM_TOKEN && only !== "topics" && only !== "release" && only !== "verify") throw new Error("缺少 NPM_TOKEN");
  if (!only || only === "topics") await updateTopics();
  if (!only || only === "release") await publishRelease();
  if (!only || only === "npm") publishNpm();
  if (only === "verify") await verify();
} catch (err) {
  console.error("ERROR:", err.message);
  process.exit(1);
}
