# 零依赖做视觉回归：Java 调 CDP 逐页巡检 + 像素采样比对（Spring Boot 3 实战）

> **代码仓库**：Gitee https://gitee.com/hustxiayuhong/CodeGen ｜ GitHub https://github.com/hustxia/majiang-codegen （觉得有用请点个 Star ⭐）
> **在线演示**：https://hustxia.github.io/majiang-codegen/ （浏览器直接看真实生成效果，无需安装任何东西）

GitHub 热榜上 `chrome-devtools-mcp` 累计接近 6 万星，MCP 已经从"协议"变成 Agent 的"基础设施"。但把浏览器调试能力交给 Agent 是一回事，把**几十个页面批量巡检、结果入库、可回归、可追责**是另一回事。

我在开源项目「码匠 CodeGen」里需要后者：生成器一次性产出 60～70 个页面，每次改模板都要确认这些页面没崩。用 Playwright 当然能做，但那意味着给一个 Java 后端引入完整的 Node 测试栈和浏览器管理逻辑。我选了一条更轻的路：

> **Java 进程调一个已有的 Node 脚本，脚本直连 Chrome 的 CDP；Java 侧只用 JDK 自带的 `java.awt.image` 做像素比对。零新增 npm 依赖，零第三方图像库。**

这篇把实现和踩过的坑完整拆开。

---

## 一、整体架构

![验收巡检看板实机截图](V9.29-验收巡检看板-效果图.png)

数据流：

```
Spring Boot 服务
  ├─ InspectExecutor ── ProcessBuilder ──> node scripts/inspect-page.mjs
  │                                          │ CDP 直连 Chrome
  │                                          │ 逐页打开 / 收集错误 / 截图
  │                                     <── stdout 单个 JSON
  ├─ ImageDiffUtil ── java.awt.image ──> 当前截图 vs 基线截图 → 差异率
  └─ InspectServiceImpl ──> 4 张表留痕（任务/页面/基线/签名）
```

关键约束有四条，写在 `InspectExecutor` 的类注释里：

```java
/**
 * V9.29 验收巡检执行器：调用 CDP 脚本逐页巡检 + 视觉回归比对。
 *
 * <p>设计约定：
 * <ul>
 *   <li>复用 scripts/inspect-page.mjs（CDP 直连，无新增 npm 依赖），不新建浏览器依赖；</li>
 *   <li>脚本 stdout 为单个 JSON（四类错误数组 + 空表格 + 截图路径），退出码 0/1/2；</li>
 *   <li>{@code ok} 不含 httpErrors，故本类自行统计四类错误判失败（坑库 mysql.md）；</li>
 *   <li>{@code --path} 以独立 argv 传参，不经 shell，无 Git Bash 路径转换问题；</li>
 *   <li>视觉比对用 java.awt.image 采样像素差异率，阈值严格大于才判崩坏。</li>
 * </ul>
 */
```

每一行都是踩出来的，后面逐条讲。

---

## 二、脚本契约：只传 JSON，不传人话

跨进程调用最怕"脚本输出给人看，调用方去猜"。我们定死三条契约：

1. **stdout 只有一个 JSON**，日志走 stderr；
2. **退出码 0 / 1 / 2**：成功 / 页面有错误 / 环境错误（浏览器没起、超时）；
3. **四类错误数组齐全**：console error、page error、HTTP error、失败请求，外加空表格标记与截图路径。

调用方不需要理解浏览器，只需要解析 JSON：

```java
List<String> cmd = new ArrayList<>();
cmd.add(nodeBin);
cmd.add(resolveScriptPath());
cmd.add("--app"); cmd.add(baseUrl);
cmd.add("--path"); cmd.add(pagePath);
cmd.add("--out"); cmd.add(shot);
cmd.add("--wait"); cmd.add(String.valueOf(waitMs));
if (token != null && !token.isBlank() && cookie != null && !cookie.isBlank()) {
    cmd.add("--token"); cmd.add(token);
    cmd.add("--cookie"); cmd.add(cookie);
}
```

注意 `--path` 是**独立 argv**，没有拼成一条 shell 字符串。这不是洁癖：在 Windows Git Bash 下，把 `/c/Users/...` 这类路径拼进 shell 命令会被 MSYS 做路径转换，页面路径里的斜杠和冒号都会被改写。用 `ProcessBuilder` 逐个传参，从根上绕开。

超时用 `waitFor(timeout, TimeUnit.SECONDS)`，超时后 `destroyForcibly()`，不能让一个卡死的页面拖住整批巡检。

---

## 三、四类错误要自己统计，别信脚本的 ok

这是第一个真实坑。

脚本返回的 `ok` 只代表"脚本正常跑完了"，**它不含 httpErrors**。如果调用方直接拿 `ok` 判定页面通过，所有 HTTP 404 / 500 都会被漏掉——而这些恰恰是生成系统最常见的问题（菜单注册了但路由没生成）。

所以判定逻辑放在 Java 侧，四类错误逐个统计：

```java
public static class PageObservation {
    public String title = "";
    public String screenshotPath = "";
    public int consoleErr;
    public int pageErr;
    public int httpErr;
    public int failedReq;
    public boolean emptyTable;
    public int tableRows = -1;
    public int paginationTotal = -1;
    public int durationMs;
    public String consoleDetail = "";
    /** 脚本是否正常完成（环境错误时 false） */
    public boolean scriptOk;
    public String errorMsg = "";
}
```

`scriptOk=false` 单独走 `ERROR` 状态，不混进 `FAIL`——浏览器没起来是环境问题，不是页面质量问题。这个区分在批量巡检时非常重要：否则一次环境故障会把整个任务染成"系统有 62 个坏页面"。

---

## 四、空表格检测：必须是双条件

第二个设计上的关键点。

判断"页面没数据"如果只看表格行数为 0，那么所有本来就空的页面（比如刚上线的字典维护页）都会被误报。我们的判定是：

> **表格 0 行 且 分页组件 total > 0 → empty_table=1**

也就是"后端明明说有数据，前端却一行都没渲染出来"，这才是真 bug。两个条件缺一不可，在页面明细表里同时存 `table_rows` 和 `pagination_total` 两个原始值，方便事后复核判定是否成立。

---

## 五、像素采样比对：用 JDK 自带的 java.awt

第三个技术点：视觉回归不需要引第三方图像库。

`ImageDiffUtil` 的完整核心逻辑：

```java
public static double diffRate(File current, File baseline) throws Exception {
    BufferedImage a = ImageIO.read(current);
    BufferedImage b = ImageIO.read(baseline);
    if (a == null || b == null) throw new IllegalArgumentException("图片无法读取");

    // 尺寸差异显著 → 直接判全差异（布局崩坏的典型信号）
    double wRatio = (double) a.getWidth() / b.getWidth();
    double hRatio = (double) a.getHeight() / b.getHeight();
    if (wRatio < 0.8 || wRatio > 1.25 || hRatio < 0.8 || hRatio > 1.25) {
        return 1.0;
    }

    int w = Math.min(a.getWidth(), b.getWidth());
    int h = Math.min(a.getHeight(), b.getHeight());
    int total = 0;
    int diff = 0;
    for (int y = 0; y < h; y += SAMPLE_STEP) {
        for (int x = 0; x < w; x += SAMPLE_STEP) {
            total++;
            int ca = a.getRGB(x, y);
            int cb = b.getRGB(x, y);
            if (channelDiff(ca, cb, 16) > 24
                    || channelDiff(ca, cb, 8) > 24
                    || channelDiff(ca, cb, 0) > 24) {
                diff++;
            }
        }
    }
    return total == 0 ? 0.0 : (double) diff / total;
}
```

三个取舍：

- **等距采样，步长 4**：1440×900 的截图只取约 1/16 的像素点，单次比对毫秒级。全图逐像素在批量巡检里是浪费；
- **RGB 任一通道差 > 24 才算差异**：过滤掉抗锯齿和压缩噪声；
- **尺寸比超出 0.8～1.25 直接判 1.0**：布局崩坏通常表现为尺寸突变，这时候逐像素比对已经没有意义。

基线用 SHA-256 做快速相等判断，字节完全一致时直接跳过像素比对：

```java
public static String sha256(File file) throws Exception {
    MessageDigest md = MessageDigest.getInstance("SHA-256");
    try (FileInputStream in = new FileInputStream(file)) {
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) md.update(buf, 0, n);
    }
    return HexFormat.of().formatHex(md.digest());
}
```

阈值判定是**严格大于**才报警（默认 0.15）。等于阈值不报，避免边界抖动把整条链卡死。

---

## 六、两个建表和基线的坑

### 坑 1：DDL 漏了 BaseEntity 审计列

页面表建完后，`selectById` 报 `Column not found`。实体继承 `BaseEntity`：

```
id / createTime / updateTime / createBy / updateBy / deleted
```

但 DDL 里少写了 `create_by` 和 `update_by`。MyBatis-Plus 的 `selectById` 会查全部列，缺一列就炸。

修法是把审计列补齐，并把它写进设计文档的全局约束：**实体继承 BaseEntity 的，DDL 必须含全部审计列**。这类坑没有技术难度，只有流程价值——写进约束之后，后面新加的表再没漏过。

### 坑 2：设基线时没验文件存在，生成了一个空 hash 基线

种子数据里写了一个虚构的截图路径，点"设为基线"，接口返回成功，基线表里存了一条 `image_hash` 为空串的记录。巡检时 `ImageIO.read` 拿到 null，任务直接失败。

修复是在设基线前强制校验：

```java
if (!Files.isRegularFile(Paths.get(path))) {
    throw new BusinessException(400, "基线截图文件不存在：" + path);
}
```

**凡是"把外部状态固化成基线"的操作，都要先验证源状态有效**，否则你会把一个错误永久固化下来。

---

## 七、验证结果

这套东西跑完三层验证的证据：

| 层次 | 结果 |
|---|---|
| 编译 | `mvn -o compile` 零错误 |
| 单元测试 | `ImageDiffUtilTest` / `InspectServiceImplTest` / `InspectExecutorTest` 共 15 用例全绿；全量 600+ 用例通过 |
| 接口冒烟 | 9 个接口场景 ALL_PASS（任务创建 / 巡检 / 汇总 / 基线 / 签名 / 边界拒绝等） |
| UI 实机 | 看板截图见上文，console 零错误 |

种子覆盖四类样本：正常页、console 错误页、空表格页、视觉崩坏页、404 页。双库（MySQL + H2）都执行 DDL 并注册 `schema-locations`——这里还有个隐藏坑：新增 DDL 脚本如果忘了注册进 H2 的 `application-h2.yml`，本地冒烟会全绿，CI 却挂一片。

---

## 八、适用边界

说清楚它不做什么，免得被当成银弹：

- **不替代 Playwright 的完整 E2E**。它只做"页面能否正常打开 + 有没有明显崩坏"，不测交互链路；
- **不做像素级完全一致**。字体渲染、动画帧、异步数据都会带来噪声，阈值必须可配；
- **需要种子数据**。空库巡检出来的"零错误"没有意义；
- **CDP 脚本要自己处理登录态**。我们通过 `--token` / `--cookie` 注入，敏感项目不要硬编码。

如果你们团队已经有 Playwright 基础设施，直接接那套更省事。这套方案的价值场景是：**Java 技术栈、不想引入新测试栈、要批量留痕并接入自己的验收看板**。

---

## 如果这个项目帮到了你

- **点个 Star** ⭐：Gitee https://gitee.com/hustxiayuhong/CodeGen （无需登录代理，顺手一点）｜ GitHub https://github.com/hustxia/majiang-codegen —— 让更多开发者少写一天 CRUD
- **国内克隆**：直接用 Gitee 镜像：`git clone https://gitee.com/hustxiayuhong/CodeGen.git`
- **先看效果再决定**：[在线演示](https://hustxia.github.io/majiang-codegen/) 展示真实生成系统的首页与数据看板
- **遇到问题**：提 [Discussions](https://github.com/hustxia/majiang-codegen/discussions) 或 Issue，我会回复
