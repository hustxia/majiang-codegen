<template>
  <div class="app-container">
    <div class="page-head">
      <span class="page-title">多 Agent 编排</span>
      <span class="page-desc">隔离式 Writer 并行：每个 Writer 独占一个 worktree，接线 / 冲突消解 / 验收只在主流程单点收口；开关 OFF 直写与隔离收口逐字节零 diff。</span>
    </div>

    <el-alert type="info" :closable="false" show-icon class="page-alert">
      <template #title><span>事前文件域切分（4 组前缀两两不重叠）→ 各写各的 worktree（越域写盘前即拒，fail-closed）→ 主流程单点 merge（串行、先写者胜）→ 与开关 OFF 直写逐文件 SHA-256 对比零 diff。</span></template>
    </el-alert>

    <div class="stats">
      <div class="stat"><div class="k">编排运行</div><div class="v blue">{{ summary.runTotal }}</div><div class="sub">已收口 {{ summary.mergedTotal }} · 待收口 {{ summary.pendingMergeTotal }} · 直写 {{ summary.sharedDoneTotal }}</div></div>
      <div class="stat"><div class="k">零 diff 通过</div><div class="v ok">{{ summary.zeroDiffPassed }}</div><div class="sub">失败 {{ summary.zeroDiffFailed }}</div></div>
      <div class="stat"><div class="k">冲突 / 越域</div><div class="v dan">{{ summary.conflictTotal }} / {{ summary.violationTotal }}</div><div class="sub">跨 Writer 同路径冲突 / 越域被拒路径</div></div>
      <div class="stat"><div class="k">并行 Writer</div><div class="v warn">{{ summary.writerTotal }}</div><div class="sub">累计产出 {{ summary.fileTotal }} 文件</div></div>
    </div>

    <el-card shadow="never" class="box">
      <template #header>
        <div class="card-header">
          <span>文件域切分 <small>两两不互为前缀 · 域重叠 {{ plan.overlapCount }} 条（{{ plan.zeroOverlap ? '零重叠' : '存在重叠' }}）</small></span>
          <el-button size="small" @click="loadPlan">刷新</el-button>
        </div>
      </template>
      <el-table :data="plan.writers" size="small" border>
        <el-table-column prop="code" label="Writer" width="96">
          <template #default="{ row }"><span class="mono">{{ row.code }}</span></template>
        </el-table-column>
        <el-table-column prop="name" label="名称" width="150" />
        <el-table-column prop="desc" label="职责" min-width="220" show-overflow-tooltip />
        <el-table-column label="文件域前缀（相对目标根）" min-width="300">
          <template #default="{ row }">
            <el-tag v-for="d in row.domains" :key="d" size="mini" type="primary" class="dom">{{ d }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card shadow="never" class="box">
      <template #header>
        <div class="card-header">
          <span>编排操作 <small>隔离运行 → 待收口 → 单点收口；零 diff 验证固定对比 SHARED 直写与 ISOLATED+merge</small></span>
        </div>
      </template>
      <div class="op-bar">
        <span class="op-label">可选目标目录</span>
        <el-input v-model="form.targetDir" size="small" clearable class="dir-input" placeholder="留空用 {base}/{runNo}/main（须为绝对路径）" />
        <el-button size="small" type="primary" :loading="busy === 'iso'" @click="runIsolated">隔离运行（ISOLATED）</el-button>
        <el-button size="small" :loading="busy === 'shared'" @click="runShared">开关 OFF 直写（SHARED）</el-button>
        <el-button size="small" type="success" :loading="busy === 'zd'" @click="doZeroDiff">零 diff 验证</el-button>
      </div>

      <div v-if="zeroDiff" class="zd-box">
        <div class="zd-head">
          <el-tag size="small" :type="zeroDiff.verdict === 'ZERO_DIFF' ? 'success' : 'danger'">{{ zeroDiff.verdict === 'ZERO_DIFF' ? '零 diff 通过' : '存在差异' }}</el-tag>
          <span class="mono zd-no">{{ zeroDiff.runNo }}</span>
          <span class="zd-meta">SHARED {{ zeroDiff.sharedFiles }} 文件 vs ISOLATED+merge {{ zeroDiff.isolatedFiles }} 文件 · 差异 {{ zeroDiff.mismatchCount }} · 冲突 {{ zeroDiff.conflictTotal }} · {{ zeroDiff.durationMs }} ms</span>
        </div>
        <div class="zd-digest">
          <div><span class="k">SHARED 树摘要</span><span class="mono">{{ zeroDiff.sharedDigest }}</span></div>
          <div><span class="k">ISOLATED 树摘要</span><span class="mono">{{ zeroDiff.isolatedDigest }}</span></div>
        </div>
        <div v-if="zeroDiff.mismatches && zeroDiff.mismatches.length" class="zd-diff">
          <div v-for="m in zeroDiff.mismatches" :key="m" class="mono">{{ m }}</div>
        </div>
      </div>
    </el-card>

    <el-card shadow="never" class="box">
      <template #header>
        <div class="card-header">
          <span>运行台账 <small>隔离运行停在 ISOLATED_READY，点「收口」才由主流程单点合并落盘</small></span>
          <el-button size="small" @click="loadRuns">刷新</el-button>
        </div>
      </template>
      <el-table :data="runs" size="small" border v-loading="runLoading" highlight-current-row @row-click="openDetail">
        <el-table-column prop="runNo" label="运行编号" width="188">
          <template #default="{ row }"><span class="mono">{{ row.runNo }}</span></template>
        </el-table-column>
        <el-table-column label="用途" width="96">
          <template #default="{ row }"><el-tag size="mini" :type="row.purpose === 'ZERO_DIFF' ? 'success' : 'info'">{{ row.purpose }}</el-tag></template>
        </el-table-column>
        <el-table-column label="模式" width="96">
          <template #default="{ row }"><el-tag size="mini" :type="row.mode === 'ISOLATED' ? 'primary' : 'warning'">{{ row.mode }}</el-tag></template>
        </el-table-column>
        <el-table-column label="状态" width="160">
          <template #default="{ row }"><el-tag size="mini" :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="产出/收口" width="96">
          <template #default="{ row }">{{ row.fileTotal }} / {{ row.mergedTotal }}</template>
        </el-table-column>
        <el-table-column label="冲突" width="64">
          <template #default="{ row }"><span :class="row.conflictTotal ? 't-dan' : ''">{{ row.conflictTotal }}</span></template>
        </el-table-column>
        <el-table-column label="耗时" width="86">
          <template #default="{ row }">{{ row.durationMs }} ms</template>
        </el-table-column>
        <el-table-column prop="summary" label="结论" min-width="240" show-overflow-tooltip />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.purpose === 'RUN' && row.mode === 'ISOLATED' && row.status === 'ISOLATED_READY'" size="mini" type="primary" @click.stop="doMerge(row)">收口</el-button>
            <el-button size="mini" @click.stop="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card v-if="detail" shadow="never" class="box">
      <template #header>
        <div class="card-header">
          <span>运行详情 <small class="mono">{{ detail.runNo }}</small> <small>· {{ detail.summary }}</small></span>
          <el-button size="small" @click="detail = null">收起</el-button>
        </div>
      </template>
      <div class="detail-meta">
        <div><span class="k">主目录</span><span class="mono">{{ detail.targetDir }}</span></div>
        <div><span class="k">产物树摘要</span><span class="mono">{{ detail.treeDigest || '-' }}</span></div>
        <div><span class="k">越域被拒</span>{{ detail.domainViolationTotal }} 条 · <span class="k">冲突</span>{{ detail.conflictTotal }} 条 · <span class="k">总耗时</span>{{ detail.durationMs }} ms</div>
      </div>
      <el-table :data="detail.worktrees" size="small" border>
        <el-table-column label="Writer" width="96">
          <template #default="{ row }"><span class="mono">{{ row.writerCode }}</span></template>
        </el-table-column>
        <el-table-column prop="writerName" label="名称" width="140" />
        <el-table-column label="状态" width="92">
          <template #default="{ row }">
            <el-tag size="mini" :type="row.status === 'FAILED' ? 'danger' : (row.status === 'MERGED' ? 'success' : 'warning')">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="fileCount" label="文件" width="60" />
        <el-table-column label="清单摘要" width="110">
          <template #default="{ row }"><span class="mono" :title="row.digest">{{ shortDigest(row.digest) }}</span></template>
        </el-table-column>
        <el-table-column prop="durationMs" label="耗时ms" width="78" />
        <el-table-column prop="worktreePath" label="worktree 目录" min-width="280" show-overflow-tooltip>
          <template #default="{ row }"><span class="mono">{{ row.worktreePath }}</span></template>
        </el-table-column>
        <el-table-column prop="errorMsg" label="异常 / 越域" min-width="160" show-overflow-tooltip />
      </el-table>
    </el-card>
  </div>
</template>

<script>
import {
  getAgentPlan, startAgentRun, mergeAgentRun, verifyZeroDiff,
  getAgentRuns, getAgentRunDetail, getAgentSummary
} from '@/api/agentWorktree'

export default {
  name: 'GenAgentWorktree',
  data() {
    return {
      summary: { runTotal: 0, mergedTotal: 0, pendingMergeTotal: 0, sharedDoneTotal: 0, zeroDiffPassed: 0, zeroDiffFailed: 0, conflictTotal: 0, violationTotal: 0, fileTotal: 0, writerTotal: 0 },
      plan: { writerTotal: 0, writers: [], overlapCount: 0, zeroOverlap: true },
      runs: [],
      runLoading: false,
      detail: null,
      zeroDiff: null,
      busy: '',
      form: { targetDir: '' }
    }
  },
  created() {
    this.loadAll()
  },
  methods: {
    loadAll() {
      this.loadPlan()
      this.loadSummary()
      this.loadRuns()
    },
    loadPlan() {
      getAgentPlan().then(res => { this.plan = res.data || this.plan })
    },
    loadSummary() {
      getAgentSummary().then(res => { this.summary = res.data || this.summary })
    },
    loadRuns() {
      this.runLoading = true
      getAgentRuns(20).then(res => { this.runs = res.data || [] })
        .finally(() => { this.runLoading = false })
    },
    payload() {
      const p = {}
      if (this.form.targetDir && this.form.targetDir.trim()) p.targetDir = this.form.targetDir.trim()
      return p
    },
    runIsolated() {
      this.busy = 'iso'
      startAgentRun({ ...this.payload(), mode: 'ISOLATED' }).then(res => {
        const r = res.data || {}
        this.$message.success(`隔离运行完成：${r.fileTotal} 文件写入 ${r.worktrees ? r.worktrees.length : 0} 个 worktree，待单点收口`)
        this.detail = r
        this.loadAll()
      }).finally(() => { this.busy = '' })
    },
    runShared() {
      this.busy = 'shared'
      startAgentRun({ ...this.payload(), mode: 'SHARED' }).then(res => {
        const r = res.data || {}
        this.$message.success(`开关 OFF 直写完成：${r.fileTotal} 文件，冲突 ${r.conflictTotal}`)
        this.detail = r
        this.loadAll()
      }).finally(() => { this.busy = '' })
    },
    doMerge(row) {
      mergeAgentRun(row.id).then(res => {
        const r = res.data || {}
        this.$message.success(`单点收口完成：合并 ${r.mergedTotal} 文件，冲突 ${r.conflictTotal}`)
        this.detail = r
        this.loadAll()
      })
    },
    doZeroDiff() {
      this.busy = 'zd'
      verifyZeroDiff(this.payload()).then(res => {
        const r = res.data || {}
        this.zeroDiff = r
        if (r.verdict === 'ZERO_DIFF') {
          this.$message.success(`零 diff 通过：${r.sharedFiles} ↔ ${r.isolatedFiles} 文件逐字节一致`)
        } else {
          this.$message.error(`零 diff 失败：${r.mismatchCount} 处差异`)
        }
        this.loadAll()
      }).finally(() => { this.busy = '' })
    },
    openDetail(row) {
      getAgentRunDetail(row.id).then(res => { this.detail = res.data || null })
    },
    shortDigest(d) {
      return d ? d.slice(0, 10) : '-'
    },
    statusType(s) {
      if (s === 'MERGED' || s === 'VERIFIED_ZERO_DIFF' || s === 'SHARED_DONE' || s === 'DONE') return 'success'
      if (s === 'ISOLATED_READY') return 'warning'
      if (s === 'FAILED' || s === 'VERIFIED_DIFF') return 'danger'
      return 'info'
    },
    statusText(s) {
      const map = {
        ISOLATED_READY: '待收口',
        MERGED: '已收口',
        SHARED_DONE: '开关OFF直写',
        VERIFIED_ZERO_DIFF: '零diff通过',
        VERIFIED_DIFF: '零diff失败',
        FAILED: '失败'
      }
      return map[s] || s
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
.stat .v.ok { color: var(--cg-success); }
.stat .sub { font-size: 9.5px; color: var(--cg-text-secondary); }
.box { margin-bottom: 14px; }
.card-header { display: flex; align-items: center; justify-content: space-between; }
.card-header small { color: var(--cg-text-secondary); font-weight: 400; font-size: 11px; margin-left: 6px; }
.mono { font-family: Consolas, Monaco, monospace; font-size: 12px; }
.dom { margin: 1px 4px 1px 0; font-family: Consolas, Monaco, monospace; }
.op-bar { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.op-label { font-size: 12px; color: var(--cg-text-secondary); }
.dir-input { width: 360px; }
.zd-box { margin-top: 12px; border: 1px solid var(--cg-border-light); border-radius: 6px; padding: 10px 12px; background: var(--cg-bg-container); }
.zd-head { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.zd-no { color: var(--cg-text-regular); }
.zd-meta { font-size: 11px; color: var(--cg-text-secondary); }
.zd-digest { margin-top: 8px; font-size: 11px; line-height: 1.8; }
.zd-digest .k { display: inline-block; width: 128px; color: var(--cg-text-secondary); }
.zd-diff { margin-top: 6px; font-size: 11px; color: var(--cg-danger); }
.detail-meta { font-size: 11.5px; line-height: 1.9; margin-bottom: 8px; }
.detail-meta .k { color: var(--cg-text-secondary); margin-right: 6px; }
.t-dan { color: var(--cg-danger); font-weight: 700; }
</style>
