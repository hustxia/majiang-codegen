<template>
  <div class="app-container">
    <div class="page-head">
      <span class="page-title">推理路由</span>
      <span class="page-desc">云边分层：敏感 / 高频任务 100% 走本地，复杂推理走云；离线可用、失败回落，每次决策全程可观测。</span>
    </div>

    <el-alert type="info" :closable="false" show-icon class="page-alert">
      <template #title><span>敏感任务强制本地（策略误配云也纠正，本地失败禁止回落防泄露）；本地任务离线可执行；需云任务离线标记 OFFLINE_BLOCKED 不静默失败；本地失败联网回落 CLOUD。路由为纯规则判定 + 模拟执行，不实际调用模型。</span></template>
    </el-alert>

    <div class="stats">
      <div class="stat"><div class="k">决策总数</div><div class="v blue">{{ summary.decisionTotal }}</div><div class="sub">策略 {{ summary.policyCount }} 条</div></div>
      <div class="stat"><div class="k">本地 / 云端</div><div class="v ok">{{ summary.localCount }} / {{ summary.cloudCount }}</div><div class="sub">本地优先降本</div></div>
      <div class="stat"><div class="k">回落 / 离线阻断</div><div class="v warn">{{ summary.fallbackCount }} / {{ summary.offlineBlockedCount }}</div><div class="sub">不阻断流水线</div></div>
      <div class="stat"><div class="k">敏感本地率</div><div class="v">{{ summary.sensitiveLocalRate }}%</div><div class="sub">目标 100%</div></div>
    </div>

    <el-card shadow="never" class="box">
      <template #header><div class="card-header"><span>路由决策 <small>选任务类型与条件 → 决策 + 理由；可模拟离线 / 本地失败</small></span></div></template>
      <div class="op-bar">
        <span class="op-label">任务类型</span>
        <el-select v-model="form.taskType" size="small" class="sel">
          <el-option v-for="t in taskTypes" :key="t" :label="t" :value="t" />
        </el-select>
        <span class="op-label">敏感度</span>
        <el-select v-model="form.sensitivity" size="small" class="sel">
          <el-option label="NORMAL" value="NORMAL" />
          <el-option label="SENSITIVE" value="SENSITIVE" />
        </el-select>
        <el-checkbox v-model="form.offline" size="small">离线</el-checkbox>
        <el-checkbox v-model="form.localCapable" size="small">本地具备能力</el-checkbox>
        <el-checkbox v-model="form.localWillFail" size="small">模拟本地失败</el-checkbox>
        <el-button size="small" type="primary" :loading="busy" @click="doRoute">决策</el-button>
      </div>
      <div v-if="result" class="result-box">
        <div class="res-head">
          <el-tag size="small" :type="decisionType(result.decision)">{{ result.decision }}</el-tag>
          <span class="mono res-model">{{ result.model }}</span>
          <span class="res-meta">{{ result.fallback ? '已回落' : '直接决策' }} · {{ result.success ? '执行成功' : '执行受阻' }} · {{ result.offline ? '离线' : '联网' }}</span>
          <span v-if="result.logId" class="mono res-id">log #{{ result.logId }}</span>
        </div>
        <div class="res-reason"><span class="k">决策理由：</span>{{ result.reason }}</div>
      </div>
    </el-card>

    <el-card shadow="never" class="box">
      <template #header><div class="card-header"><span>路由策略 <small>按任务类型配置首选层；敏感任务始终本地（fail-safe）</small></span><el-button size="small" @click="loadPolicies">刷新</el-button></div></template>
      <el-table :data="policies" size="small" border>
        <el-table-column prop="taskType" label="任务类型" width="120"><template #default="{ row }"><span class="mono">{{ row.taskType }}</span></template></el-table-column>
        <el-table-column prop="sensitivity" label="敏感度" width="110"><template #default="{ row }"><el-tag size="mini" :type="row.sensitivity === 'SENSITIVE' ? 'danger' : 'info'">{{ row.sensitivity }}</el-tag></template></el-table-column>
        <el-table-column prop="preferredTier" label="首选层" width="100"><template #default="{ row }"><el-tag size="mini" :type="row.preferredTier === 'CLOUD' ? 'warning' : 'success'">{{ row.preferredTier }}</el-tag></template></el-table-column>
        <el-table-column prop="reason" label="理由" min-width="260" show-overflow-tooltip />
        <el-table-column label="启用" width="80"><template #default="{ row }"><el-tag size="mini" :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '是' : '否' }}</el-tag></template></el-table-column>
      </el-table>
    </el-card>

    <el-card shadow="never" class="box">
      <template #header><div class="card-header"><span>决策台账 <small>每次决策落一条：任务 / 决策 / 模型 / 理由 / 离线 / 结果</small></span>
        <el-select v-model="logFilter" size="small" class="sel" @change="p => { logQuery.decision = p; logQuery.pageNum = 1; loadLogs() }">
          <el-option label="全部决策" value="" />
          <el-option label="LOCAL" value="LOCAL" />
          <el-option label="CLOUD" value="CLOUD" />
          <el-option label="FALLBACK_CLOUD" value="FALLBACK_CLOUD" />
          <el-option label="OFFLINE_BLOCKED" value="OFFLINE_BLOCKED" />
        </el-select>
      </div></template>
      <el-table :data="logs" size="small" border v-loading="logLoading">
        <el-table-column prop="createTime" label="时间" width="160" />
        <el-table-column prop="taskType" label="任务" width="110"><template #default="{ row }"><span class="mono">{{ row.taskType }}</span></template></el-table-column>
        <el-table-column prop="decision" label="决策" width="150"><template #default="{ row }"><el-tag size="mini" :type="decisionType(row.decision)">{{ row.decision }}</el-tag></template></el-table-column>
        <el-table-column prop="model" label="模型" width="180"><template #default="{ row }"><span class="mono">{{ row.model }}</span></template></el-table-column>
        <el-table-column label="离线" width="70"><template #default="{ row }"><el-tag size="mini" :type="row.offline ? 'warning' : 'info'">{{ row.offline ? '是' : '否' }}</el-tag></template></el-table-column>
        <el-table-column label="结果" width="80"><template #default="{ row }"><el-tag size="mini" :type="row.success ? 'success' : 'danger'">{{ row.success ? '成功' : '受阻' }}</el-tag></template></el-table-column>
        <el-table-column prop="reason" label="理由" min-width="260" show-overflow-tooltip />
      </el-table>
      <div class="pager"><el-pagination small layout="total, prev, pager, next" :total="logTotal" :page-size="logQuery.pageSize" :current-page="logQuery.pageNum" @current-change="p => { logQuery.pageNum = p; loadLogs() }" /></div>
    </el-card>
  </div>
</template>

<script>
import { inferPolicies, inferRoute, inferLogs, inferSummary } from '@/api/inferRoute'

export default {
  name: 'InferRoute',
  data() {
    return {
      summary: { decisionTotal: 0, policyCount: 0, localCount: 0, cloudCount: 0, fallbackCount: 0, offlineBlockedCount: 0, sensitiveLocalRate: 0 },
      taskTypes: ['SENSITIVE', 'MODELING', 'GENERATE', 'VERIFY', 'CHAT'],
      form: { taskType: 'MODELING', sensitivity: 'NORMAL', offline: false, localCapable: true, localWillFail: false },
      result: null,
      policies: [],
      logs: [], logTotal: 0, logLoading: false,
      logFilter: '',
      logQuery: { pageNum: 1, pageSize: 8, decision: '' },
      busy: false
    }
  },
  created() { this.loadSummary(); this.loadPolicies(); this.loadLogs() },
  methods: {
    decisionType(d) {
      if (d === 'LOCAL') return 'success'
      if (d === 'CLOUD') return 'primary'
      if (d === 'FALLBACK_CLOUD') return 'warning'
      return 'danger'
    },
    loadSummary() { inferSummary().then(res => { this.summary = res.data || this.summary }) },
    loadPolicies() { inferPolicies().then(res => { this.policies = res.data || [] }) },
    loadLogs() {
      this.logLoading = true
      inferLogs({ ...this.logQuery }).then(res => {
        const d = res.data || {}; this.logs = d.records || []; this.logTotal = d.total || 0
      }).finally(() => { this.logLoading = false })
    },
    doRoute() {
      this.busy = true
      inferRoute({ ...this.form }).then(res => {
        this.result = res.data || {}
        this.$message.success('决策：' + this.result.decision)
        this.loadSummary(); this.loadLogs()
      }).finally(() => { this.busy = false })
    }
  }
}
</script>

<style scoped>
.page-alert { margin-bottom: 14px; }
.stats { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; margin-bottom: 14px; }
.stat { background: var(--cg-bg-container); border: 1px solid var(--cg-border-light); border-radius: 7px; padding: 11px 12px; }
.stat .k { font-size: 10.5px; color: var(--cg-text-secondary); }
.stat .v { font-size: 20px; font-weight: 700; margin: 4px 0 2px; }
.stat .v.blue { color: var(--cg-primary); }
.stat .v.ok { color: var(--cg-success); }
.stat .v.warn { color: var(--cg-warning); }
.stat .sub { font-size: 9.5px; color: var(--cg-text-secondary); }
.box { margin-bottom: 14px; }
.card-header { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.card-header small { color: var(--cg-text-secondary); font-weight: 400; font-size: 11px; margin-left: 6px; }
.mono { font-family: Consolas, Monaco, monospace; font-size: 12px; }
.op-bar { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.op-label { font-size: 12px; color: var(--cg-text-secondary); }
.sel { width: 130px; }
.result-box { margin-top: 12px; border: 1px solid var(--cg-border-light); border-radius: 6px; padding: 10px 12px; background: var(--cg-bg-container); }
.res-head { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.res-model { color: var(--cg-text-regular); }
.res-meta { font-size: 11px; color: var(--cg-text-secondary); }
.res-id { color: var(--cg-text-secondary); }
.res-reason { margin-top: 8px; font-size: 11.5px; }
.res-reason .k { color: var(--cg-text-secondary); }
.pager { margin-top: 8px; text-align: right; }
</style>
