<template>
  <div class="app-container">
    <div class="page-head">
      <span class="page-title">上下文工程</span>
      <span class="page-desc">进 LLM 前压缩冗余上下文（token 瘦身 ≥20%）+ 低 token 热注入最新 Web 规范，模板变量契约全程不破。</span>
    </div>

    <el-alert type="info" :closable="false" show-icon class="page-alert">
      <template #title><span>压缩只删冗余不改语义：双花括号 / 美元花括号形式的模板变量视为契约字段保留；token 口径固定可复现（中文 1 字≈1 token，其余 4 字符≈1 token）；规范按文件关键词命中后低 token 注入。</span></template>
    </el-alert>

    <div class="stats">
      <div class="stat"><div class="k">评测次数</div><div class="v blue">{{ summary.evalCount }}</div><div class="sub">契约通过 {{ summary.contractOkCount }} · 失败 {{ summary.contractFailCount }}</div></div>
      <div class="stat"><div class="k">平均 token 降幅</div><div class="v ok">{{ summary.avgReductionPct }}%</div><div class="sub">目标 ≥ 20%</div></div>
      <div class="stat"><div class="k">平均注入 token</div><div class="v warn">{{ summary.avgInjectedTokens }}</div><div class="sub">规范热注入成本</div></div>
      <div class="stat"><div class="k">规范片段</div><div class="v">{{ summary.snippetTotal }}</div><div class="sub">累计命中 {{ summary.specHitTotal }}</div></div>
    </div>

    <el-card shadow="never" class="box">
      <template #header>
        <div class="card-header"><span>上下文压缩评测 <small>粘贴原始上下文 → 压缩 → 查看降幅 / 契约 / 步骤明细</small></span></div>
      </template>
      <div class="op-bar">
        <span class="op-label">场景</span>
        <el-select v-model="form.scene" size="small" class="scene-sel">
          <el-option label="GENERAL" value="GENERAL" />
          <el-option label="FRONTEND" value="FRONTEND" />
          <el-option label="BACKEND" value="BACKEND" />
        </el-select>
        <el-checkbox v-model="form.save" size="small">落评测记录</el-checkbox>
        <el-button size="small" type="primary" :loading="busy === 'compact'" @click="doCompact">压缩</el-button>
        <el-button size="small" @click="loadDemo">填入示例</el-button>
      </div>
      <el-input v-model="form.raw" type="textarea" :rows="6" size="small" class="area" placeholder="粘贴待压缩的上下文（含 tool 输出 / 日志 / 文件片段 / {{模板变量}}）" />

      <div v-if="compact" class="result-box">
        <div class="res-head">
          <el-tag size="small" :type="compact.contractOk ? 'success' : 'danger'">{{ compact.contractOk ? '契约通过 · 0 幻觉字段' : '契约失败' }}</el-tag>
          <span class="res-meta">token {{ compact.rawTokens }} → {{ compact.compressedTokens }} · 字符 {{ compact.rawChars }} → {{ compact.compressedChars }} · 降幅 <b :class="compact.reductionPct >= 20 ? 't-ok' : 't-dan'">{{ compact.reductionPct }}%</b></span>
          <span v-if="compact.logId" class="mono res-id">log #{{ compact.logId }}</span>
        </div>
        <div class="res-vars">模板变量：<el-tag v-for="v in compact.variablesArr" :key="v" size="mini" type="info" class="vtag">{{ v }}</el-tag><span v-if="!compact.variablesArr.length" class="muted">无</span></div>
        <div class="res-steps">压缩步骤：<span class="mono">{{ (compact.steps || []).join(' → ') }}</span></div>
        <div class="res-cols">
          <div><div class="col-h">压缩后上下文</div><pre class="code">{{ compact.compressed }}</pre></div>
        </div>
      </div>
    </el-card>

    <el-card shadow="never" class="box">
      <template #header>
        <div class="card-header"><span>规范热注入 <small>按生成文件关键词命中最新规范，低 token 注入；预算 0 表示不限</small></span></div>
      </template>
      <div class="op-bar">
        <span class="op-label">场景</span>
        <el-select v-model="inj.scene" size="small" class="scene-sel">
          <el-option label="FRONTEND" value="FRONTEND" />
          <el-option label="BACKEND" value="BACKEND" />
          <el-option label="GENERAL" value="GENERAL" />
        </el-select>
        <el-input v-model="inj.files" size="small" clearable class="dir-input" placeholder="生成文件清单/关键词，如 src/views/order/dialog.vue modal" />
        <span class="op-label">预算</span>
        <el-input-number v-model="inj.budget" :min="0" :max="2000" size="small" controls-position="right" />
        <el-button size="small" type="primary" :loading="busy === 'inject'" @click="doInject">注入</el-button>
      </div>
      <div v-if="inject" class="result-box">
        <div class="res-head">
          <el-tag size="small" type="primary">命中 {{ inject.hits.length }} 条规范</el-tag>
          <span class="res-meta">注入 token <b>{{ inject.injectedTokens }}</b> · 跳过 {{ inject.skippedTokens }}</span>
        </div>
        <div v-if="inject.hits.length" class="hit-list">
          <div v-for="h in inject.hits" :key="h.snippetKey" class="hit"><span class="mono">{{ h.snippetKey }}</span><span class="hit-title">{{ h.title }}</span><span class="hit-cost">{{ h.tokenCost }} tok</span></div>
        </div>
        <pre class="code inject-code">{{ inject.injected || '（无命中规范）' }}</pre>
        <div v-if="inject.reasons && inject.reasons.length" class="res-steps muted">{{ inject.reasons.join('；') }}</div>
      </div>
    </el-card>

    <el-card shadow="never" class="box">
      <template #header>
        <div class="card-header"><span>评测台账 <small>每次落库评测可追溯降幅 / 契约 / 步骤</small></span><el-button size="small" @click="loadLogs">刷新</el-button></div>
      </template>
      <el-table :data="logs" size="small" border v-loading="logLoading">
        <el-table-column prop="createTime" label="时间" width="160" />
        <el-table-column prop="scene" label="场景" width="100">
          <template #default="{ row }"><el-tag size="mini">{{ row.scene }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="rawTokens" label="原始 token" width="100" />
        <el-table-column prop="compressedTokens" label="压缩 token" width="100" />
        <el-table-column prop="reductionPct" label="降幅" width="90">
          <template #default="{ row }"><span :class="row.reductionPct >= 20 ? 't-ok' : 't-dan'">{{ row.reductionPct }}%</span></template>
        </el-table-column>
        <el-table-column prop="variableCount" label="变量数" width="80" />
        <el-table-column label="契约" width="90">
          <template #default="{ row }"><el-tag size="mini" :type="row.contractOk ? 'success' : 'danger'">{{ row.contractOk ? '通过' : '失败' }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="steps" label="步骤" min-width="260" show-overflow-tooltip />
      </el-table>
      <div class="pager"><el-pagination small layout="total, prev, pager, next" :total="logTotal" :page-size="logQuery.pageSize" :current-page="logQuery.pageNum" @current-change="p => { logQuery.pageNum = p; loadLogs() }" /></div>
    </el-card>

    <el-card shadow="never" class="box">
      <template #header><div class="card-header"><span>规范片段库 <small>最新 Web / 后端规范（低 token 摘要）</small></span><el-button size="small" @click="loadSnippets">刷新</el-button></div></template>
      <el-table :data="snippets" size="small" border>
        <el-table-column prop="snippetKey" label="规范 key" width="180"><template #default="{ row }"><span class="mono">{{ row.snippetKey }}</span></template></el-table-column>
        <el-table-column prop="title" label="标题" width="180" />
        <el-table-column prop="scene" label="场景" width="100"><template #default="{ row }"><el-tag size="mini">{{ row.scene }}</el-tag></template></el-table-column>
        <el-table-column prop="tokenCost" label="token" width="80" />
        <el-table-column prop="priority" label="优先级" width="80" />
        <el-table-column label="启用" width="80"><template #default="{ row }"><el-tag size="mini" :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '是' : '否' }}</el-tag></template></el-table-column>
        <el-table-column prop="content" label="内容（注入正文）" min-width="300" show-overflow-tooltip />
      </el-table>
    </el-card>
  </div>
</template>

<script>
import { listSnippets, compactContext, injectSpec, contextLogs, contextSummary } from '@/api/contextEngineering'

const DEMO = [
  '// auto-generated header with a very long redundant comment about the pipeline configuration',
  '# generator config description line that should be dropped during compression',
  '', '', '',
  'SELECT * FROM {{table}}    WHERE    ${column}   =   1;',
  '  ',
  'log line repeated below',
  'log line repeated below',
  'log line repeated below',
  '// keep this template variable {{table}} in comment',
  '生成用户订单表的查询   这是一段中文说明文字用于占据token数量',
  'log line repeated below',
].join('\n')

export default {
  name: 'ContextEngineering',
  data() {
    return {
      summary: { evalCount: 0, avgReductionPct: 0, avgInjectedTokens: 0, contractOkCount: 0, contractFailCount: 0, snippetTotal: 0, specHitTotal: 0 },
      form: { raw: DEMO, scene: 'GENERAL', save: false },
      inj: { scene: 'FRONTEND', files: 'src/views/order/dialog.vue modal confirm', budget: 0 },
      compact: null,
      inject: null,
      logs: [], logTotal: 0, logLoading: false,
      logQuery: { pageNum: 1, pageSize: 8 },
      snippets: [],
      busy: ''
    }
  },
  created() {
    this.loadSummary(); this.loadLogs(); this.loadSnippets()
  },
  methods: {
    loadSummary() { contextSummary().then(res => { this.summary = res.data || this.summary }) },
    loadSnippets() { listSnippets().then(res => { this.snippets = res.data || [] }) },
    loadLogs() {
      this.logLoading = true
      contextLogs({ ...this.logQuery }).then(res => {
        const d = res.data || {}; this.logs = d.records || []; this.logTotal = d.total || 0
      }).finally(() => { this.logLoading = false })
    },
    loadDemo() { this.form.raw = DEMO },
    doCompact() {
      this.busy = 'compact'
      compactContext({ raw: this.form.raw, scene: this.form.scene, save: this.form.save })
        .then(res => {
          const d = res.data || {}
          this.compact = { ...d, variablesArr: Array.isArray(d.variables) ? d.variables : Object.keys(d.variables || {}) }
          this.$message.success('压缩完成：降幅 ' + d.reductionPct + '%' + (d.contractOk ? '，契约通过' : '，契约失败'))
          if (this.form.save) { this.loadSummary(); this.loadLogs() }
        })
        .finally(() => { this.busy = '' })
    },
    doInject() {
      this.busy = 'inject'
      injectSpec({ ...this.inj }).then(res => {
        this.inject = res.data || {}
        this.$message.success('命中 ' + (this.inject.hits || []).length + ' 条规范，注入 ' + this.inject.injectedTokens + ' token')
      }).finally(() => { this.busy = '' })
    }
  }
}
</script>

<style scoped>
.page-alert { margin-bottom: 14px; }
.stats { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; margin-bottom: 14px; }
.stat { background: var(--cg-bg-container); border: 1px solid var(--cg-border-light); border-radius: 7px; padding: 11px 12px; }
.stat .k { font-size: 10.5px; color: var(--cg-text-secondary); }
.stat .v { font-size: 22px; font-weight: 700; margin: 4px 0 2px; }
.stat .v.blue { color: var(--cg-primary); }
.stat .v.ok { color: var(--cg-success); }
.stat .v.warn { color: var(--cg-warning); }
.stat .sub { font-size: 9.5px; color: var(--cg-text-secondary); }
.box { margin-bottom: 14px; }
.card-header { display: flex; align-items: center; justify-content: space-between; }
.card-header small { color: var(--cg-text-secondary); font-weight: 400; font-size: 11px; margin-left: 6px; }
.mono { font-family: Consolas, Monaco, monospace; font-size: 12px; }
.op-bar { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-bottom: 10px; }
.op-label { font-size: 12px; color: var(--cg-text-secondary); }
.scene-sel { width: 130px; }
.dir-input { width: 360px; }
.area { margin-top: 4px; }
.result-box { margin-top: 12px; border: 1px solid var(--cg-border-light); border-radius: 6px; padding: 10px 12px; background: var(--cg-bg-container); }
.res-head { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.res-meta { font-size: 11px; color: var(--cg-text-secondary); }
.res-id { color: var(--cg-text-secondary); }
.res-vars { margin-top: 8px; font-size: 11.5px; }
.vtag { margin-left: 4px; font-family: Consolas, Monaco, monospace; }
.res-steps { margin-top: 6px; font-size: 11px; color: var(--cg-text-secondary); line-height: 1.6; }
.res-cols { margin-top: 8px; }
.col-h { font-size: 11px; color: var(--cg-text-secondary); margin-bottom: 4px; }
.code { background: var(--cg-bg-page); border: 1px solid var(--cg-border-lighter); border-radius: 4px; padding: 8px; font-family: Consolas, Monaco, monospace; font-size: 11.5px; line-height: 1.6; white-space: pre-wrap; word-break: break-all; max-height: 220px; overflow: auto; }
.hit-list { margin-top: 8px; display: flex; flex-wrap: wrap; gap: 6px; }
.hit { border: 1px solid var(--cg-border-light); border-radius: 4px; padding: 3px 8px; font-size: 11px; display: flex; gap: 8px; }
.hit-title { color: var(--cg-text-regular); }
.hit-cost { color: var(--cg-text-secondary); }
.inject-code { margin-top: 8px; }
.t-ok { color: var(--cg-success); font-weight: 700; }
.t-dan { color: var(--cg-danger); font-weight: 700; }
.muted { color: var(--cg-text-secondary); }
.pager { margin-top: 8px; text-align: right; }
</style>
