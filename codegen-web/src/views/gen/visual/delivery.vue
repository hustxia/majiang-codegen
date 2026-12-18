<template>
  <div class="app-container">
    <div class="page-head">
      <span class="page-title">视觉交付</span>
      <span class="page-desc">截图 → 可复现关键帧序列 + 回归签名：同输入两次渲染帧摘要一致，逐帧与基线比对可定位差异，签名可验。</span>
    </div>

    <el-alert type="info" :closable="false" show-icon class="page-alert">
      <template #title><span>不引入外部渲染服务：产出「可复现关键帧清单 + 演示步骤」作为视频化交付物；帧摘要口径固定（SHA-256），稳定态取帧；差异帧占比 ≤ 阈值视为通过，误报可调阈值回填。</span></template>
    </el-alert>

    <div class="stats">
      <div class="stat"><div class="k">交付总数</div><div class="v blue">{{ summary.deliveryTotal }}</div><div class="sub">通过 {{ summary.passCount }} · 失败 {{ summary.failCount }}</div></div>
      <div class="stat"><div class="k">可复现</div><div class="v ok">{{ summary.reproducibleCount }}</div><div class="sub">同输入摘要一致</div></div>
      <div class="stat"><div class="k">验签通过</div><div class="v ok">{{ summary.verifyOkCount }}</div><div class="sub">SHA-256 签名</div></div>
      <div class="stat"><div class="k">差异帧</div><div class="v warn">{{ summary.diffFrameTotal }}</div><div class="sub">跨全部交付累计</div></div>
    </div>

    <el-card shadow="never" class="box">
      <template #header><div class="card-header"><span>演示渲染 <small>步骤序列 → 关键帧 + 清单摘要 + 签名 + 基线比对</small></span></div></template>
      <div class="op-bar">
        <span class="op-label">标题</span>
        <el-input v-model="form.title" size="small" class="dir-input" placeholder="交付标题" />
        <span class="op-label">基线</span>
        <el-select v-model="form.baselineId" size="small" class="sel">
          <el-option label="无（自身基线）" :value="0" />
          <el-option label="订单系统演示基线 (#9301001)" :value="9301001" />
        </el-select>
        <span class="op-label">差异阈值%</span>
        <el-input-number v-model="form.diffThreshold" :min="0" :max="100" size="small" controls-position="right" />
        <el-button size="small" type="primary" :loading="busy" @click="doRender">渲染</el-button>
      </div>
      <div class="steps-edit">
        <div v-for="(s, i) in form.steps" :key="i" class="step-row">
          <span class="step-no">帧 {{ i + 1 }}</span>
          <el-input v-model="s.page" size="small" class="step-page" placeholder="页面/路由" />
          <el-input v-model="s.description" size="small" class="step-desc" placeholder="演示步骤描述" />
          <el-button size="small" type="danger" plain @click="form.steps.splice(i, 1)" :disabled="form.steps.length <= 1">删</el-button>
        </div>
        <el-button size="small" @click="form.steps.push({ page: '', description: '' })">+ 加一帧</el-button>
        <el-button size="small" @click="resetDemo">恢复示例</el-button>
      </div>

      <div v-if="render" class="result-box">
        <div class="res-head">
          <el-tag size="small" :type="render.verdict === 'PASS' ? 'success' : 'danger'">{{ render.verdict }}</el-tag>
          <span class="res-meta">{{ render.frameCount }} 帧 · 差异 {{ render.diffFrames }} · {{ render.reproducible ? '可复现' : '不可复现' }} · {{ render.verifyOk ? '验签通过' : '验签失败' }}</span>
          <span v-if="render.deliveryId" class="mono res-id">delivery #{{ render.deliveryId }}</span>
        </div>
        <div class="res-line"><span class="k">清单摘要</span><span class="mono">{{ render.manifestDigest }}</span></div>
        <div class="res-line"><span class="k">回归签名</span><span class="mono">{{ render.signature }}</span></div>
        <div v-if="render.diffs && render.diffs.length" class="diff-list">
          <div v-for="df in render.diffs" :key="df.frameNo" class="diff-row">
            <span class="t-dan">帧 {{ df.frameNo }} 差异</span>
            <span class="mono">基线 {{ short(df.baselineDigest) }}</span>
            <span class="mono">当前 {{ short(df.currentDigest) }}</span>
          </div>
        </div>
        <div class="frame-grid">
          <div v-for="f in render.frames" :key="f.frameNo" class="frame-card" :class="f.diff ? 'bad' : ''">
            <div class="fc-head"><span class="fc-no">#{{ f.frameNo }}</span><span class="mono">{{ f.page }}</span></div>
            <div class="fc-desc">{{ f.description }}</div>
            <div class="fc-digest mono">{{ short(f.digest) }}</div>
            <el-tag size="mini" :type="f.diff ? 'danger' : 'success'">{{ f.diff ? '差异' : '一致' }}</el-tag>
          </div>
        </div>
        <div class="verify-bar">
          <el-button size="small" @click="doVerify">验签此交付</el-button>
          <span v-if="verify" class="verify-res" :class="verify.verifyOk ? 't-ok' : 't-dan'">{{ verify.message }}</span>
        </div>
      </div>
    </el-card>

    <el-card shadow="never" class="box">
      <template #header><div class="card-header"><span>交付台账 <small>每次渲染落一条：帧数 / 摘要 / 差异 / 签名 / 结论</small></span><el-button size="small" @click="loadDeliveries">刷新</el-button></div></template>
      <el-table :data="deliveries" size="small" border v-loading="listLoading" highlight-current-row @row-click="openDelivery">
        <el-table-column prop="createTime" label="时间" width="160" />
        <el-table-column prop="title" label="标题" min-width="150" />
        <el-table-column prop="stepCount" label="帧数" width="70" />
        <el-table-column label="差异帧" width="80"><template #default="{ row }"><span :class="row.diffFrames ? 't-dan' : ''">{{ row.diffFrames }}</span></template></el-table-column>
        <el-table-column label="可复现" width="80"><template #default="{ row }"><el-tag size="mini" :type="row.reproducible ? 'success' : 'danger'">{{ row.reproducible ? '是' : '否' }}</el-tag></template></el-table-column>
        <el-table-column label="验签" width="80"><template #default="{ row }"><el-tag size="mini" :type="row.verifyOk ? 'success' : 'danger'">{{ row.verifyOk ? '通过' : '失败' }}</el-tag></template></el-table-column>
        <el-table-column label="结论" width="80"><template #default="{ row }"><el-tag size="mini" :type="row.verdict === 'PASS' ? 'success' : 'danger'">{{ row.verdict }}</el-tag></template></el-table-column>
      </el-table>
      <div class="pager"><el-pagination small layout="total, prev, pager, next" :total="listTotal" :page-size="listQuery.pageSize" :current-page="listQuery.pageNum" @current-change="p => { listQuery.pageNum = p; loadDeliveries() }" /></div>
    </el-card>
  </div>
</template>

<script>
import { renderVisual, verifyVisual, visualDeliveries, visualSummary, visualFrames } from '@/api/visualDelivery'

const DEMO = [
  { page: '/login', description: '登录页' },
  { page: '/gen/table', description: '数据建模页' },
  { page: '/gen/pipeline', description: '流水线执行页' },
  { page: '/gen/output', description: '交付输出页' }
]

export default {
  name: 'VisualDelivery',
  data() {
    return {
      summary: { deliveryTotal: 0, passCount: 0, failCount: 0, reproducibleCount: 0, verifyOkCount: 0, diffFrameTotal: 0 },
      form: { title: '订单系统演示基线（复现）', baselineId: 9301001, diffThreshold: 0, steps: DEMO.map(s => ({ ...s })) },
      render: null,
      verify: null,
      deliveries: [], listTotal: 0, listLoading: false,
      listQuery: { pageNum: 1, pageSize: 8 },
      busy: false
    }
  },
  created() { this.loadSummary(); this.loadDeliveries() },
  methods: {
    short(s) { return s ? s.slice(0, 16) + '…' : '' },
    resetDemo() { this.form.steps = DEMO.map(s => ({ ...s })) },
    loadSummary() { visualSummary().then(res => { this.summary = res.data || this.summary }) },
    loadDeliveries() {
      this.listLoading = true
      visualDeliveries({ ...this.listQuery }).then(res => {
        const d = res.data || {}; this.deliveries = d.records || []; this.listTotal = d.total || 0
      }).finally(() => { this.listLoading = false })
    },
    doRender() {
      const steps = this.form.steps.filter(s => s.page && s.description)
      if (!steps.length) { this.$message.warning('至少填写一帧完整的页面与描述'); return }
      this.busy = true; this.verify = null
      renderVisual({ projectId: 1, title: this.form.title, steps,
        baselineId: this.form.baselineId, diffThreshold: this.form.diffThreshold })
        .then(res => {
          this.render = res.data || {}
          this.$message.success('渲染完成：' + this.render.verdict + '，' + this.render.frameCount + ' 帧')
          this.loadSummary(); this.loadDeliveries()
        }).finally(() => { this.busy = false })
    },
    doVerify() {
      if (!this.render || !this.render.deliveryId) return
      verifyVisual({ deliveryId: this.render.deliveryId }).then(res => { this.verify = res.data || {} })
    },
    openDelivery(row) {
      if (!row || !row.id) return
      visualFrames(row.id).then(res => {
        const frames = res.data || []
        this.render = {
          deliveryId: row.id, title: row.title, verdict: row.verdict,
          frameCount: row.stepCount, diffFrames: row.diffFrames,
          reproducible: !!row.reproducible, verifyOk: !!row.verifyOk,
          manifestDigest: row.manifestDigest, signature: row.signature, diffs: [],
          frames: frames.map(f => ({ frameNo: f.frameNo, page: f.page, description: f.description,
            digest: f.frameDigest, baselineDigest: f.baselineDigest, diff: f.diff }))
        }
        this.verify = null
      })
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
.card-header { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.card-header small { color: var(--cg-text-secondary); font-weight: 400; font-size: 11px; margin-left: 6px; }
.mono { font-family: Consolas, Monaco, monospace; font-size: 11.5px; }
.op-bar { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-bottom: 10px; }
.op-label { font-size: 12px; color: var(--cg-text-secondary); }
.dir-input { width: 240px; }
.sel { width: 220px; }
.steps-edit { border: 1px solid var(--cg-border-light); border-radius: 6px; padding: 10px; background: var(--cg-bg-container); }
.step-row { display: flex; align-items: center; gap: 8px; margin-bottom: 6px; }
.step-no { font-size: 11px; color: var(--cg-text-secondary); width: 34px; }
.step-page { width: 200px; }
.step-desc { width: 300px; }
.result-box { margin-top: 12px; border: 1px solid var(--cg-border-light); border-radius: 6px; padding: 10px 12px; background: var(--cg-bg-container); }
.res-head { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.res-meta { font-size: 11px; color: var(--cg-text-secondary); }
.res-id { color: var(--cg-text-secondary); }
.res-line { margin-top: 7px; font-size: 11px; }
.res-line .k { display: inline-block; width: 68px; color: var(--cg-text-secondary); }
.diff-list { margin-top: 8px; }
.diff-row { display: flex; gap: 12px; font-size: 11px; padding: 3px 0; }
.frame-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px; margin-top: 10px; }
.frame-card { border: 1px solid var(--cg-border-light); border-radius: 6px; padding: 8px 10px; background: var(--cg-bg-container); }
.frame-card.bad { border-color: var(--cg-danger); }
.fc-head { display: flex; align-items: center; gap: 6px; }
.fc-no { font-size: 11px; font-weight: 700; color: var(--cg-primary); }
.fc-desc { font-size: 11px; color: var(--cg-text-regular); margin: 5px 0; }
.fc-digest { font-size: 10px; color: var(--cg-text-secondary); margin-bottom: 6px; }
.verify-bar { margin-top: 10px; display: flex; align-items: center; gap: 10px; }
.verify-res { font-size: 11.5px; }
.t-ok { color: var(--cg-success); font-weight: 700; }
.t-dan { color: var(--cg-danger); font-weight: 700; }
.pager { margin-top: 8px; text-align: right; }
</style>
