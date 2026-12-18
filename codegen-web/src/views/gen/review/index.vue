<template>
  <div class="app-container">
    <div class="page-head">
      <span class="page-title">生成物审查</span>
      <span class="page-desc">AI Code Review 左移：确定性规则负责文件过滤与行号定位，LLM 专注上下文理解；人工推翻率回填驱动规则置信度阈值闭环。</span>
    </div>

    <el-alert type="info" :closable="false" show-icon class="page-alert">
      <template #title><span>先审后落盘：DET 规则层按文件/行号逐行定位（0 漏审），LLM 层只做语义理解；人工推翻（FALSE_POSITIVE）进入规则置信度阈值闭环——推翻率 ≥30% 阈值 0.80→0.90，≥50% →0.95，低置信只提示不阻断（不改 CI 门禁定义）。</span></template>
    </el-alert>

    <div class="stats">
      <div class="stat"><div class="k">审查问题</div><div class="v blue">{{ summary.issueCount }}</div><div class="sub">BLOCKER {{ summary.blockerCount }} · WARN {{ summary.warnCount }}</div></div>
      <div class="stat"><div class="k">人工反馈</div><div class="v">{{ summary.feedbackTotal }}</div><div class="sub">DET {{ summary.detCount }} · LLM {{ summary.llmCount }}</div></div>
      <div class="stat"><div class="k">推翻率</div><div class="v dan">{{ pct(summary.dismissRate) }}</div><div class="sub">推翻 {{ summary.dismissCount }} / 反馈 {{ summary.feedbackTotal }}</div></div>
      <div class="stat"><div class="k">已调阈值规则</div><div class="v warn">{{ summary.adjustedRuleCount }}</div><div class="sub">规则全集 {{ summary.ruleCount }} 条</div></div>
    </div>

    <el-card shadow="never" class="box">
      <template #header>
        <div class="card-header">
          <span>规则置信度阈值 <small>回填闭环：推翻率 → 阈值（基线 0.80 / 观察 0.90 / 深观察 0.95）</small></span>
          <el-button size="small" @click="loadRuleStats">刷新</el-button>
        </div>
      </template>
      <el-table :data="ruleStats" size="small" border v-loading="ruleLoading" max-height="330">
        <el-table-column prop="ruleId" label="规则" width="80">
          <template #default="{ row }"><span class="mono">{{ row.ruleId }}</span></template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
        <el-table-column label="引擎" width="72">
          <template #default="{ row }"><el-tag size="mini" :type="row.engine === 'LLM' ? 'warning' : 'primary'">{{ row.engine }}</el-tag></template>
        </el-table-column>
        <el-table-column label="原级别" width="88">
          <template #default="{ row }"><el-tag size="mini" :type="row.severity === 'BLOCKER' ? 'danger' : 'warning'">{{ row.severity }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="totalFeedback" label="反馈数" width="72" />
        <el-table-column prop="dismissCount" label="推翻数" width="72" />
        <el-table-column label="推翻率" width="82">
          <template #default="{ row }">{{ Number(row.dismissRate || 0).toFixed(4) }}</template>
        </el-table-column>
        <el-table-column label="置信度阈值" width="98">
          <template #default="{ row }"><b>{{ Number(row.confidenceThreshold || 0).toFixed(2) }}</b></template>
        </el-table-column>
        <el-table-column label="状态" width="84">
          <template #default="{ row }">
            <el-tag size="mini" :type="row.adjusted === 1 ? 'danger' : 'info'">{{ row.adjusted === 1 ? '已上调' : '基线' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="adjustReason" label="调整理由" min-width="240" show-overflow-tooltip />
      </el-table>
    </el-card>

    <el-card shadow="never" class="box">
      <template #header>
        <div class="card-header">
          <span>行级审查注释 <small>按文件分组 · 行号升序 · 可推翻/确认</small></span>
          <div>
            <el-select v-model="reportId" size="small" filterable placeholder="选择审查报告" class="r-sel" @change="loadAnnotation">
              <el-option v-for="r in reports" :key="r.id" :label="reportLabel(r)" :value="r.id" />
            </el-select>
            <el-button size="small" type="primary" @click="loadAnnotation">载入注释</el-button>
          </div>
        </div>
      </template>
      <div v-if="annotation && annotation.fileCount === 0" class="empty-tip">该报告没有问题行</div>
      <div v-for="f in (annotation ? annotation.files : [])" :key="f.filePath" class="file-block">
        <div class="file-head">
          <el-tag size="mini" type="primary">DET {{ f.detCount }}</el-tag>
          <el-tag v-if="f.llmCount" size="mini" type="warning">LLM {{ f.llmCount }}</el-tag>
          <span class="path">{{ f.filePath }}</span>
          <span class="cnt">{{ f.issueCount }} 行</span>
        </div>
        <el-table :data="f.lines" size="small" border>
          <el-table-column prop="lineNo" label="行号" width="64" />
          <el-table-column prop="ruleId" label="规则" width="72">
            <template #default="{ row }"><span class="mono">{{ row.ruleId }}</span></template>
          </el-table-column>
          <el-table-column label="级别" width="90">
            <template #default="{ row }"><el-tag size="mini" :type="row.severity === 'BLOCKER' ? 'danger' : 'warning'">{{ row.severity }}</el-tag></template>
          </el-table-column>
          <el-table-column prop="message" label="问题" min-width="220" show-overflow-tooltip />
          <el-table-column label="❌ 命中 / ✅ 修正" min-width="300">
            <template #default="{ row }">
              <div v-if="row.badSnippet" class="snippet bad">{{ row.badSnippet }}</div>
              <div v-if="row.fixSnippet" class="snippet good">{{ row.fixSnippet }}</div>
            </template>
          </el-table-column>
          <el-table-column label="反馈" width="160">
            <template #default="{ row }">
              <template v-if="row.feedbackVerdict">
                <el-tag size="mini" :type="row.feedbackVerdict === 'FALSE_POSITIVE' ? 'danger' : 'success'">
                  {{ row.feedbackVerdict === 'FALSE_POSITIVE' ? '已推翻' : '已确认' }}
                </el-tag>
              </template>
              <template v-else>
                <el-button size="mini" type="danger" @click="doFeedback(row, 'FALSE_POSITIVE')">推翻</el-button>
                <el-button size="mini" type="success" @click="doFeedback(row, 'CONFIRMED')">确认</el-button>
              </template>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-card>

    <el-card shadow="never" class="box">
      <template #header>
        <div class="card-header">
          <span>反馈台账</span>
          <el-select v-model="fbQuery.verdict" size="small" clearable placeholder="全部裁决" class="v-sel" @change="searchFeedback">
            <el-option label="推翻 FALSE_POSITIVE" value="FALSE_POSITIVE" />
            <el-option label="确认 CONFIRMED" value="CONFIRMED" />
          </el-select>
        </div>
      </template>
      <el-table :data="feedbacks" size="small" border v-loading="fbLoading">
        <el-table-column prop="issueId" label="Issue" min-width="180">
          <template #default="{ row }"><span class="mono">{{ row.issueId }}</span></template>
        </el-table-column>
        <el-table-column prop="ruleId" label="规则" width="76">
          <template #default="{ row }"><span class="mono">{{ row.ruleId }}</span></template>
        </el-table-column>
        <el-table-column label="裁决" width="150">
          <template #default="{ row }">
            <el-tag size="mini" :type="row.verdict === 'FALSE_POSITIVE' ? 'danger' : 'success'">{{ row.verdict }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="reason" label="理由" min-width="240" show-overflow-tooltip />
        <el-table-column prop="reviewer" label="反馈人" width="90" />
      </el-table>
      <el-pagination class="pager" background layout="total, prev, pager, next"
        :current-page="fbQuery.pageNum" :page-size="fbQuery.pageSize" :total="fbTotal"
        @current-change="p => { fbQuery.pageNum = p; loadFeedback() }" />
    </el-card>
  </div>
</template>

<script>
import {
  getReviewSummary, getReviewRuleStats, submitReviewFeedback,
  getReviewFeedbackPage, getReviewAnnotation, getReviewReports
} from '@/api/review'

export default {
  name: 'GenReview',
  data() {
    return {
      summary: { issueCount: 0, blockerCount: 0, warnCount: 0, detCount: 0, llmCount: 0, feedbackTotal: 0, dismissCount: 0, dismissRate: 0, adjustedRuleCount: 0, ruleCount: 0 },
      ruleStats: [],
      ruleLoading: false,
      reports: [],
      reportId: null,
      annotation: null,
      feedbacks: [],
      fbTotal: 0,
      fbLoading: false,
      fbQuery: { pageNum: 1, pageSize: 10, verdict: '' }
    }
  },
  created() {
    this.loadSummary()
    this.loadRuleStats()
    this.loadFeedback()
    this.loadReports()
  },
  methods: {
    loadSummary() {
      getReviewSummary().then(res => { this.summary = res.data || this.summary })
    },
    loadRuleStats() {
      this.ruleLoading = true
      getReviewRuleStats().then(res => { this.ruleStats = res.data || [] })
        .finally(() => { this.ruleLoading = false })
    },
    loadReports() {
      getReviewReports(20).then(res => {
        this.reports = res.data || []
        if (!this.reportId && this.reports.length) {
          this.reportId = this.reports[0].id
          this.loadAnnotation()
        }
      })
    },
    loadAnnotation() {
      if (!this.reportId) return
      getReviewAnnotation(this.reportId).then(res => { this.annotation = res.data || null })
    },
    doFeedback(row, verdict) {
      const submit = (reason) => {
        submitReviewFeedback({ issueId: row.issueId, verdict: verdict, reason: reason || '' }).then(res => {
          const r = res.data || {}
          this.$message.success(`已${verdict === 'FALSE_POSITIVE' ? '推翻' : '确认'}：${r.ruleId || row.ruleId} 推翻率 ${Number(r.dismissRate || 0).toFixed(4)}，阈值 ${Number(r.confidenceThreshold || 0).toFixed(2)}（${r.adjusted === 1 ? '已上调' : '基线'}）`)
          this.loadAnnotation()
          this.loadSummary()
          this.loadRuleStats()
          this.loadFeedback()
        })
      }
      if (verdict === 'FALSE_POSITIVE') {
        this.$prompt('推翻理由（可选）', '标记为误报', { inputPlaceholder: '如：测试类反例 SQL / 误匹配', confirmButtonText: '确定推翻', cancelButtonText: '取消' })
          .then(({ value }) => submit(value))
          .catch(() => {})
      } else {
        submit('')
      }
    },
    loadFeedback() {
      this.fbLoading = true
      getReviewFeedbackPage(this.fbQuery).then(res => {
        const page = res.data || {}
        this.feedbacks = page.records || []
        this.fbTotal = page.total || 0
      }).finally(() => { this.fbLoading = false })
    },
    searchFeedback() {
      this.fbQuery.pageNum = 1
      this.loadFeedback()
    },
    pct(rate) {
      return (Number(rate || 0) * 100).toFixed(1) + '%'
    },
    reportLabel(r) {
      const t = (r.createTime || '').replace('T', ' ').slice(0, 16)
      return `#${r.id} · ${r.status} · ${r.issueCount} 问题 / ${r.fileCount} 文件${t ? ' · ' + t : ''}`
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
.stat .v.dan { color: var(--cg-danger); }
.stat .v.warn { color: var(--cg-warning); }
.stat .sub { font-size: 9.5px; color: var(--cg-text-secondary); }
.box { margin-bottom: 14px; }
.card-header { display: flex; align-items: center; justify-content: space-between; }
.card-header small { color: var(--cg-text-secondary); font-weight: 400; font-size: 11px; margin-left: 6px; }
.mono { font-family: Consolas, Monaco, monospace; font-size: 12px; }
.r-sel { width: 340px; margin-right: 8px; }
.v-sel { width: 190px; }
.pager { margin-top: 12px; text-align: right; }
.empty-tip { color: var(--cg-text-secondary); font-size: 12px; padding: 8px 0; }
.file-block { margin-bottom: 10px; }
.file-head { display: flex; align-items: center; gap: 8px; background: #f3f6fd; border: 1px solid var(--cg-border); border-radius: 4px; padding: 5px 9px; margin-bottom: 6px; }
.file-head .path { font-family: Consolas, Monaco, monospace; font-size: 11px; color: var(--cg-text-regular); word-break: break-all; }
.file-head .cnt { margin-left: auto; color: var(--cg-text-secondary); font-size: 11px; white-space: nowrap; }
.snippet { font-family: Consolas, Monaco, monospace; font-size: 11px; line-height: 1.5; border-radius: 3px; padding: 2px 6px; margin-bottom: 3px; white-space: pre-wrap; word-break: break-all; }
.snippet.bad { background: #fdf1f1; border: 1px solid #f3c9c9; color: #a33; }
.snippet.good { background: #eef8f2; border: 1px solid #bfe6ce; color: #1c7a48; }
</style>
