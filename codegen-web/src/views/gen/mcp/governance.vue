<template>
  <div class="app-container">
    <div class="page-head">
      <span class="page-title">MCP 权限治理</span>
      <span class="page-desc">工具三级分级、白名单与 4 类高危动作人工确认闭环；未知工具默认拒绝（fail-closed）。</span>
    </div>

    <el-alert type="warning" :closable="false" show-icon class="page-alert">
      <template #title><span>建库 / 部署 / 网络访问 / 数据外发 四类高危动作必须经人工确认；守卫判定为 need_confirm 时不会直接放行。</span></template>
    </el-alert>

    <el-card shadow="never" class="box">
      <template #header>
        <div class="card-header">
          <span>工具安全策略</span>
          <small>{{ policies.length }} 个真实工具 · 分级 READ/WRITE/DANGEROUS</small>
        </div>
      </template>
      <el-table :data="policies" size="small" border v-loading="loading">
        <el-table-column prop="toolName" label="工具名" min-width="220">
          <template #default="{ row }"><span class="mono">{{ row.toolName }}</span></template>
        </el-table-column>
        <el-table-column prop="displayName" label="说明" min-width="180" />
        <el-table-column label="分级" width="110">
          <template #default="{ row }"><el-tag size="mini" :type="riskTag(row.riskLevel)">{{ row.riskLevel }}</el-tag></template>
        </el-table-column>
        <el-table-column label="白名单" width="90">
          <template #default="{ row }"><el-tag size="mini" :type="row.whitelistEnabled === 1 ? 'success' : 'info'">{{ row.whitelistEnabled === 1 ? '是' : '否' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="需确认" width="90">
          <template #default="{ row }"><el-tag size="mini" :type="row.needConfirm === 1 ? 'danger' : 'info'">{{ row.needConfirm === 1 ? '是' : '否' }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="dangerTypes" label="高危类型" min-width="200" show-overflow-tooltip />
      </el-table>
    </el-card>

    <el-card shadow="never" class="box">
      <template #header><span>调用守卫试算</span></template>
      <div class="guard-form">
        <el-select v-model="guard.toolName" size="small" filterable clearable placeholder="选择工具" class="g-tool">
          <el-option v-for="p in policies" :key="p.toolName" :label="p.toolName" :value="p.toolName" />
        </el-select>
        <el-input v-model="guard.argsJson" size="small" type="textarea" :rows="2" placeholder='入参 JSON，如 {"pipelineId":123}' class="g-args" />
        <el-button size="small" type="primary" @click="doGuard">判定</el-button>
      </div>
      <div v-if="guardResult" class="guard-result">
        <el-tag :type="decisionTag(guardResult.decision)" size="small">{{ guardResult.decision }}</el-tag>
        <span class="g-reason">{{ guardResult.reason }}</span>
        <span v-if="guardResult.dangerType" class="g-danger">命中：{{ guardResult.dangerType }}<span v-if="guardResult.confirmId"> · 确认单 #{{ guardResult.confirmId }}</span></span>
      </div>
      <div class="flow" v-if="guardResult">
        <span class="step ok">查策略</span>→<span class="step ok">白名单校验</span>→<span class="step ok">分级识别</span>→
        <span :class="['step', guardResult.decision === 'NEED_CONFIRM' ? 'danger' : 'ok']">{{ guardResult.decision === 'NEED_CONFIRM' ? '高危拦截 → 建确认单' : '分级通过' }}</span>→
        <span :class="['step', guardResult.decision === 'NEED_CONFIRM' ? '' : 'ok']">人工批准</span>→<span class="step ok">放行执行</span>
      </div>
    </el-card>

    <el-card shadow="never" class="box">
      <template #header>
        <div class="card-header">
          <span>高危确认台账 <small>REQUESTED / APPROVED / REJECTED</small></span>
          <el-select v-model="query.status" size="small" clearable placeholder="全部状态" class="cat-select" @change="loadConfirms">
            <el-option label="待确认 REQUESTED" value="REQUESTED" />
            <el-option label="已批准 APPROVED" value="APPROVED" />
            <el-option label="已驳回 REJECTED" value="REJECTED" />
          </el-select>
        </div>
      </template>
      <el-table :data="confirms" size="small" border v-loading="confirmLoading">
        <el-table-column prop="id" label="ID" width="120">
          <template #default="{ row }"><span class="mono">{{ row.id }}</span></template>
        </el-table-column>
        <el-table-column prop="toolName" label="工具" min-width="200">
          <template #default="{ row }"><span class="mono">{{ row.toolName }}</span></template>
        </el-table-column>
        <el-table-column prop="dangerType" label="高危类型" width="130" />
        <el-table-column prop="reason" label="原因" min-width="240" show-overflow-tooltip />
        <el-table-column label="状态" width="110">
          <template #default="{ row }"><el-tag size="mini" :type="statusTag(row.status)">{{ row.status }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="confirmedBy" label="确认人" width="100" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'REQUESTED'">
              <el-button size="mini" type="success" @click="doDecide(row, 'approve')">批准</el-button>
              <el-button size="mini" type="danger" @click="doDecide(row, 'reject')">驳回</el-button>
            </template>
            <span v-else class="muted">已决</span>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pager" background layout="total, prev, pager, next"
        :current-page="query.pageNum" :page-size="query.pageSize" :total="confirmTotal"
        @current-change="p => { query.pageNum = p; loadConfirms() }" />
    </el-card>
  </div>
</template>

<script>
import {
  getPolicies, guardCall, getConfirmPage, approveConfirm, rejectConfirm
} from '@/api/mcpGovernance'

export default {
  name: 'GenMcpGovernance',
  data() {
    return {
      loading: false,
      policies: [],
      guard: { toolName: '', argsJson: '{}' },
      guardResult: null,
      confirmLoading: false,
      confirms: [],
      confirmTotal: 0,
      query: { pageNum: 1, pageSize: 10, status: '' }
    }
  },
  created() {
    this.loadPolicies()
    this.loadConfirms()
  },
  methods: {
    loadPolicies() {
      this.loading = true
      getPolicies().then(res => { this.policies = res.data || [] })
        .finally(() => { this.loading = false })
    },
    doGuard() {
      let args = {}
      try { args = JSON.parse(this.guard.argsJson || '{}') } catch (e) { this.$message.error('入参 JSON 格式错误'); return }
      guardCall({ toolName: this.guard.toolName, arguments: args }).then(res => {
        this.guardResult = res.data
        if (this.guardResult && this.guardResult.confirmId) this.loadConfirms()
      })
    },
    loadConfirms() {
      this.confirmLoading = true
      getConfirmPage(this.query).then(res => {
        const page = res.data || {}
        this.confirms = page.records || []
        this.confirmTotal = page.total || 0
      }).finally(() => { this.confirmLoading = false })
    },
    doDecide(row, action) {
      const call = action === 'approve' ? approveConfirm(row.id) : rejectConfirm(row.id)
      call.then(() => { this.$message.success(action === 'approve' ? '已批准' : '已驳回'); this.loadConfirms() })
    },
    riskTag(level) { return { READ: 'info', WRITE: 'warning', DANGEROUS: 'danger' }[level] || 'info' },
    decisionTag(d) { return { ALLOW: 'success', NEED_CONFIRM: 'warning', DENY: 'danger' }[d] || 'info' },
    statusTag(s) { return { REQUESTED: 'warning', APPROVED: 'success', REJECTED: 'info', DENY: 'danger' }[s] || 'info' }
  }
}
</script>

<style scoped>
.page-alert { margin-bottom: 14px; }
.box { margin-bottom: 14px; }
.card-header { display: flex; align-items: center; justify-content: space-between; }
.card-header small { color: var(--cg-text-secondary); font-weight: 400; font-size: 11px; margin-left: 6px; }
.mono { font-family: Consolas, Monaco, monospace; font-size: 12px; }
.flow { display: flex; align-items: center; gap: 6px; font-size: 10.5px; color: var(--cg-text-secondary); margin-top: 12px; flex-wrap: wrap; }
.flow .step { background: #f3f6fd; border: 1px solid var(--cg-border); border-radius: 4px; padding: 3px 8px; }
.flow .step.danger { background: #fdeaea; color: var(--cg-danger); border-color: #f3c9c9; }
.flow .step.ok { background: #e8f7ef; color: var(--cg-success); border-color: #bfe6ce; }
.guard-form { display: flex; gap: 8px; align-items: flex-start; }
.g-tool { width: 260px; }
.g-args { flex: 1; }
.guard-result { margin-top: 12px; display: flex; gap: 10px; align-items: center; }
.g-reason { color: var(--cg-text-regular); font-size: 12px; }
.g-danger { color: var(--cg-danger); font-size: 12px; }
.cat-select { width: 180px; }
.pager { margin-top: 12px; text-align: right; }
.muted { color: var(--cg-text-secondary); }
</style>
