# 别急着上向量数据库：我用 200 行 Java 给 AI 代码生成器做了跨会话记忆召回

> **代码仓库**：Gitee https://gitee.com/hustxiayuhong/CodeGen ｜ GitHub https://github.com/hustxia/majiang-codegen （觉得有用请点个 Star ⭐）
> **在线演示**：https://hustxia.github.io/majiang-codegen/ （浏览器直接看真实生成效果，无需安装任何东西）

CSDN 热榜上《检索增强生成：Embedding、向量数据库与 Java RAG 实现原理》挂了 1.5 万热度，GitHub Trending 上 AI Agent 记忆、上下文工程、skill 化的项目霸榜——**"给 Agent 加记忆"已经是 2026 年最热的方向之一**。

但热榜文章给的方案清一色是：Embedding 模型 + 向量数据库（Milvus / Qdrant / pgvector）。我在给自己的开源项目「码匠 CodeGen」做跨会话记忆时，算了一笔账就放弃了这条路：

- 我的服务器是 **纯 CPU 的 i5-10210U**，跑不动 Embedding 推理；
- 记忆条目最多几百条，**项目内语料极小**；
- 引一个向量库，运维成本比记忆功能本身还重；
- 单测里无法复现向量结果，**召回质量没法回归测试**。

所以我选了一条被热榜忽略的路：**中文 2-gram 切分 + TF 向量 + 余弦相似度，全部本地确定性计算，零外部依赖，200 行 Java 搞定**。这篇把设计取舍和踩过的坑完整拆开，结论先放这：语料小的场景，向量数据库是杀鸡用牛刀，而且牛刀还不一定锋利。

---

## 一、三层记忆模型：不是所有记忆都值得记

![跨会话记忆看板实机截图](V9.32-跨会话记忆看板-实机验证.png)

先定分层，再谈召回。参考认知科学的分类，我把记忆拆成三层，`gen_memory_item` 表里用 `layer` 字段区分：

| 层 | 记什么 | 生命周期 | 召回权重 |
|---|---|---|---|
| **WORKING** | 当前会话的临时决策（"这版用红色主题"） | 带 `expire_time`，过期自动衰减 | 未过期 0.6，过期 **0.06** |
| **FACT** | 项目宪法切片、确认过的规格（"所有金额按分存储"） | 永久，人工维护 | 1.0 |
| **EPISODE** | 历史事件（"V9.31 上线时踩过 N+13"） | 永久，可禁用 | 0.9 |

层因子不是拍脑袋定的，写在召回评分函数里（`MemoryServiceImpl.layerFactor`）：

```java
private double layerFactor(GenMemoryItem item) {
    if (GenMemoryItem.LAYER_FACT.equals(item.getLayer())) return 1.0d;
    if (GenMemoryItem.LAYER_EPISODE.equals(item.getLayer())) return 0.9d;
    if (GenMemoryItem.LAYER_WORKING.equals(item.getLayer())) {
        boolean expired = item.getExpireTime() != null && item.getExpireTime().isBefore(LocalDateTime.now());
        return expired ? 0.06d : 0.6d;
    }
    return 0.5d;
}
```

**设计意图**：FACT 是项目的"宪法"，永远最优先；EPISODE 是历史，略降权；WORKING 最容易过时，过期的直接打到 0.06——相当于软删除，不用物理清理行，召回层自然沉底。

这一层解决了"记什么"，真正踩坑的是"怎么召回"。

## 二、向量化：中文 2-gram + TF，故意不引 IDF

核心类 `MemoryVectorizer`（`com/codegen/support/MemoryVectorizer.java`），完整实现不到 80 行：

```java
/** 文本转 TF 向量：英文按 token，中文按 2-gram，去停用词 */
public Map<String, Integer> vectorize(String text) {
    Map<String, Integer> vec = new HashMap<>();
    if (!StringUtils.hasText(text)) return vec;
    String lower = text.toLowerCase();
    Matcher m = TOKEN.matcher(lower);
    while (m.find()) {
        String token = m.group();
        if (token.length() >= 2 && !STOP_WORDS.contains(token)) {
            vec.merge(token, 1, Integer::sum);
        }
    }
    // 中文 2-gram：只取 CJK 连续段，避免标点跨段误切
    Matcher cjk = Pattern.compile("[\\u4e00-\\u9fa5]{2,}").matcher(lower);
    while (cjk.find()) {
        String segment = cjk.group();
        for (int i = 0; i + 1 < segment.length(); i++) {
            String gram = segment.substring(i, i + 2);
            if (!STOP_WORDS.contains(gram)) vec.merge(gram, 1, Integer::sum);
        }
    }
    return vec;
}
```

三个关键取舍，每条都是踩坑或权衡出来的：

**1. 中文为什么用 2-gram 而不是分词器？** 引 HanLP / jieba 意味着词典维护、模型文件、版本升级，而且我的记忆条目是短句（"金额按分存储"），2-gram 切成「金额/额按/按分」足以表达语义。**语料越短，粗粒度切分的鲁棒性反而越好**。

**2. 为什么只用 TF 不用 TF-IDF？** 这是整个设计里最反直觉的一条。直觉上 IDF 能压制常见词，但我的语料是"单个项目内的几百条记忆"，词表本身就小，IDF 会把"项目""生成"这种项目内高频但真实的词过度压制——**小语料下 IDF 放大的是噪声不是信号**。实测 TF-only 的召回排序已经足够，还省掉了 IDF 表的维护。

**3. 停用词为什么只有十几个？** 只过滤真正干扰排序的虚词（"的/了/和/that/the"），不过滤领域词。停用词表是双刃剑：删错一个领域词，召回就永远缺一块。

## 三、召回：余弦相似度 + 层因子 + 召回日志留痕

召回接口的骨架（`MemoryServiceImpl.recall`）：

```java
public MemoryRecallVO recall(MemoryRecallDTO dto) {
    Map<String, Integer> qVec = vectorizer.vectorize(dto.getQuery());
    // 候选池：同项目 + 启用态，最多 500 条（超了标记 truncated）
    List<GenMemoryItem> pool = itemMapper.selectPage(...).getRecords();

    List<MemoryRecallItemVO> hits = new ArrayList<>();
    if (!qVec.isEmpty()) {
        for (GenMemoryItem item : pool) {
            double score = vectorizer.cosine(qVec, vectorizer.vectorize(
                    item.getTitle() + " " + item.getContentMd() + " " + nz(item.getTags())))
                    * weightOf(item) * layerFactor(item);
            if (score >= minScore.doubleValue()) hits.add(hit);
        }
    }
    hits.sort(Comparator.comparingDouble(MemoryRecallItemVO::getScore).reversed());
    // topK 截断 + 每次召回写 gen_memory_recall_log（query / 命中数 / 耗时）
}
```

三个工程细节：

1. **500 条候选上限**：全量扫一遍余弦在几百条规模下是毫秒级，不需要 ANN 索引；超上限打 `truncated` 标记提示该清理了。
2. **评分三因子相乘**：相似度 × 人工权重 × 层因子，任何一环都能独立调，不会牵一发动全身。
3. **召回日志**：每次召回落 `gen_memory_recall_log`，这样"召回质量差"从玄学变成可以按 query 维度复盘的数据。

**可复现性是这套方案最大的隐藏收益**：同样的输入永远同样的分数，单测可以精确断言"这条 query 应该命中这条记忆"。换 Embedding 方案，模型一升级全量断言作废。

## 四、自动捕获：幂等键防重复记忆

记忆靠人手填一定会荒废，所以加了自动捕获（`MemoryServiceImpl.capture`）：扫描项目的宪法切片、质量门禁报告、巡检签名、发布链记录，自动转成记忆条目。核心是幂等键防重：

```java
// 现有键集合（含软删行，避免唯一键冲突）
Set<String> existing = itemMapper.selectList(new LambdaQueryWrapper<GenMemoryItem>()
                .eq(GenMemoryItem::getProjectId, projectId))
        .stream().map(this::sourceKey).collect(Collectors.toSet());
// ... 每个候选条目先查 sourceKey，存在就跳过
if (addIfAbsent(projectId, LAYER_FACT, KIND_CONSTITUTION_SLICE, ...)) {
    vo.setAdded(vo.getAdded() + 1);
}
```

**注意 `existing` 是含软删行的全量集合**——第一版只查未删除行，结果软删过的条目重新捕获时撞唯一索引。幂等键查重必须把墓碑行也算进去。

## 五、踩坑实录：雪花 ID 在 HTTP 边界的精度丢失

这套功能上线时踩的最后一个坑，和记忆算法无关但值得单独说：

**现象**：前端看板里记忆 ID 列显示 `1930000000000000001`、`1930000000000000002` 变成了换行截断的错位数字，部分行点击详情 404。

**根因**：雪花 ID 是 19 位 Long，超过 JavaScript `Number.MAX_SAFE_INTEGER`（16 位），JSON 反序列化时后几位直接变 0。

**修复**：所有出参在 HTTP 边界字符串化，入参同理：

```java
hit.setId(String.valueOf(item.getId()));  // VO 里 id 用 String 接
```

**教训**：任何含雪花 ID 的 VO，id 字段一律 String；这不是格式偏好，是精度正确性。这类 ID 相关的错在前端表现得很诡异（截断、末位归零、404），后端日志全绿，排查成本极高——在边界上一次修对，比在前端到处 `BigInt` 处理便宜十倍。

## 六、什么时候才真的需要向量数据库

写这篇不是为了否定向量数据库，而是划清适用边界：

| 场景 | 选择 |
|---|---|
| 项目内记忆 / 规则检索，几百条短文本 | **本地 TF + 余弦**，零依赖、可复现、毫秒级 |
| 文档级 RAG，上万条长文本、跨语言 | 向量数据库 + Embedding，值得 |
| 纯 CPU 部署、单测要断言召回结果 | **本地确定性方案**几乎无替代 |

判断标准就一句话：**你的语料规模和精度要求，是否配得上 Embedding + 向量库的复杂度**。我的答案是暂时不配——等记忆条目过万、出现跨语言需求，再升级不迟。而且因为召回接口签名没变（`recall(query, layers, topK)`），到时候把 `MemoryVectorizer` 换成向量实现，上层一行不用动。

---

## 如果这个项目帮到了你

- **点个 Star** ⭐：Gitee https://gitee.com/hustxiayuhong/CodeGen （无需登录代理，顺手一点）｜ GitHub https://github.com/hustxia/majiang-codegen —— 让更多开发者少写一天 CRUD
- **国内克隆**：直接用 Gitee 镜像：`git clone https://gitee.com/hustxiayuhong/CodeGen.git`
- **先看效果再决定**：[在线演示](https://hustxia.github.io/majiang-codegen/) 展示真实生成系统的首页与数据看板
- **遇到问题**：提 [Discussions](https://github.com/hustxia/majiang-codegen/discussions) 或 Issue，我会回复
