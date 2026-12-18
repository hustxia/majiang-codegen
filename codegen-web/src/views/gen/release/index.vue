<template>
  <div class="app-container">
    <div class="page-head">
      <span class="page-title">集成发布联调</span>
      <span class="page-desc">门禁 → 巡检 → 签名三卡点全链路：一条链一次出厂联调，失败停卡留证</span>
      <div class="spacer" />
      <el-button size="small" type="primary" @click="openCreate"><el-icon><Plus /></el-icon>发起联调</el-button>
      <el-button size="small" @click="reload"><el-icon><Refresh /></el-icon>刷新</el-button>
    </div>

    <!-- 汇总卡：口径与 /gen/release/overview 一致 -->
    <el-row :gutter="12" class="stats">
      <el-col :span="4">
        <el-card shadow="never"><div class="stat-k">交付链总数</div><div class="stat-v">{{ overview.chainTotal || 0 }}</div><div class="stat-sub">最近 {{ overview.latestTime || '—' }}</div></el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="never"><div class="stat-k">已签名出厂</div><div class="stat-v ok">{{ overview.signed || 0 }}</div><div class="stat-sub">PASS 签名留痕</div></el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="never"><div class="stat-k">已驳回</div><div class="stat-v bad">{{ overview.rejected || 0 }}</div><div class="stat-sub">REJECT 终态</div></el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="never"><div class="stat-k">门禁未过</div><div class="stat-v" :class="overview.gateFail ? 'bad' : ''">{{ overview.gateFail || 0 }}</div><div class="stat-sub">BLOCKER 待修复</div></el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="never"><div class="stat-k">进行中</div><div class="stat-v">{{ overview.inProgress || 0 }}</div><div class="stat-sub">INIT / GATE_PASS 等</div></el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="never"><div class="stat-k">卡点</div><div class="stat-v">3</div><div class="stat-sub">门禁 → 巡检 → 签名</div></el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="filter-card">
      <span class="label">项目</span>
      <el-select v-model="projectId" size="small" filterable placeholder="全部项目" clearable class="sel" @change="reload">
        <el-option v-for="p in projects" :key="p.id" :label="p.projectName" :value="p.id" />
      </el-select>
      <span class="label">链状态</span>
      <el-select v-model="query.status" size="small" clearable placeholder="全部" class="sel-sm" @change="loadChains">
        <el-option v-for="(label, key) in CHAIN_STATUS" :key="key" :label="label" :value="key" />
      </el-select>
      <el-button size="small" @click="loadChains"><el-icon><Search /></el-icon>查询</el-button>
    </el-card>

    <el-card shadow="never">
      <el-table :data="chains" size="small" v-loading="loading" border highlight-current-row :row-key="r => r.id">
        <el-table-column label="链ID" width="80"><template #default="s">#{{ s.row.id }}</template></el-table-column>
        <el-table-column prop="chainName" label="链名称" min-width="150" show-overflow-tooltip />
        <el-table-column label="链状态" width="100">
          <template #default="s"><el-tag size="mini" :type="statusTag(s.row.status)">{{ CHAIN_STATUS[s.row.status] || s.row.status }}</el-tag></template>
        </el-table-column>
        <el-table-column label="卡点进度" width="230">
          <template #default="s">
            <span class="gate-dot" :class="dotClass(s.row, 'gate')" />
            <span class="dot-label">门禁</span>
            <span class="gate-dot" :class="dotClass(s.row, 'inspect')" />
            <span class="dot-label">巡检</span>
            <span class="gate-dot" :class="dotClass(s.row, 'sign')" />
            <span class="dot-label">签名</span>
          </template>
        </el-table-column>
        <el-table-column label="BLOCKER" width="90">
          <template #default="s"><span :class="s.row.blockerCount ? 'bad' : ''">{{ s.row.blockerCount || 0 }}</span></template>
        </el-table-column>
        <el-table-column prop="lastMsg" label="最近回显" min-width="220" show-overflow-tooltip />
        <el-table-column prop="createTime" label="创建时间" width="150" />
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="s">
            <el-button type="text" size="mini" @click.stop="openDetail(s.row)">详情</el-button>
            <el-button type="text" size="mini" :disabled="terminal(s.row)" @click.stop="gate(s.row)">跑门禁</el-button>
            <el-button type="text" size="mini" :disabled="s.row.status !== 'GATE_PASS' && s.row.status !== 'INSPECT_PASS'" @click.stop="inspect(s.row)">巡检</el-button>
            <el-button type="text" size="mini" :disabled="terminal(s.row)" @click.stop="openSign(s.row)">签名</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination background layout="total, prev, pager, next, sizes" :total="total"
                     v-model:current-page="query.pageNum" v-model:page-size="query.pageSize"
                     :page-sizes="[10, 20, 50]" @current-change="loadChains" @size-change="loadChains" class="pager" />
    </el-card>

    <!-- 发起联调 -->
    <el-dialog title="发起联调" v-model="createVisible" width="480px" append-to-body>
      <el-form label-width="90px" size="small">
        <el-form-item label="项目" required>
          <el-select v-model="createForm.projectId" filterable placeholder="选择项目" style="width:100%">
            <el-option v-for="p in projects" :key="p.id" :label="p.projectName" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="链名称" required>
          <el-input v-model="createForm.chainName" maxlength="128" placeholder="如：村务系统出厂联调" />
        </el-form-item>
        <el-form-item label="门禁表清单">
          <el-input v-model="createForm.tableIds" placeholder="表ID逗号分隔，可空后续补填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="createVisible = false">取消</el-button>
        <el-button size="small" type="primary" :loading="creating" @click="doCreate">创建</el-button>
      </template>
    </el-dialog>

    <!-- 链详情：三卡点时间线 -->
    <el-drawer title="交付链详情" v-model="detailVisible" size="620px" append-to-body>
      <div v-if="detail" class="detail-body">
        <div class="detail-head">
          <span class="detail-name">{{ detail.chainName }}</span>
          <el-tag size="mini" :type="statusTag(detail.status)">{{ CHAIN_STATUS[detail.status] || detail.status }}</el-tag>
        </div>
        <div class="detail-sub">项目 #{{ detail.projectId }} · 链 #{{ detail.id }} · 创建于 {{ detail.createTime }}</div>
        <div class="detail-sub" v-if="detail.tableIds">门禁表清单：{{ detail.tableIds }}</div>

        <el-steps :active="stepActive(detail)" align-center class="steps" process-status="finish"
                  :status="stepStatus(detail)">
          <el-step title="门禁" :description="detail.gateStatus === 'PASS' ? 'PASS' : (detail.blockerCount ? 'BLOCKER ' + detail.blockerCount : '未跑')" />
          <el-step title="巡检" :description="detail.inspectStatus === 'PASS' ? '全页 PASS' : (detail.inspectStatus || '未跑')" />
          <el-step title="签名" :description="detail.signConclusion || '未签'" />
        </el-steps>

        <el-alert v-if="detail.lastMsg" :title="detail.lastMsg" type="info" :closable="false" class="last-msg" />

        <el-collapse v-model="openPanels">
          <el-collapse-item title="门禁报告摘要" name="gate">
            <template v-if="detail.gateReport">
              <div class="kv"><span>报告</span><b>#{{ detail.gateReport.reportId }} · {{ detail.gateReport.status }} · 引擎 {{ detail.gateReport.engine }}</b></div>
              <div class="kv"><span>统计</span><b>BLOCKER {{ detail.gateReport.blockerCount }} / 警告 {{ detail.gateReport.warnCount }} / 问题 {{ detail.gateReport.issueCount }} / 文件 {{ detail.gateReport.fileCount }}</b></div>
              <div class="kv"><span>耗时</span><b>{{ detail.gateReport.elapsedMs }} ms</b></div>
              <div class="kv" v-if="detail.gateReport.message"><span>摘要</span><b>{{ detail.gateReport.message }}</b></div>
              <div class="muted hint">行级 ❌→✅ 修复建议在「生成作业 / 质量门禁」报告页查看</div>
            </template>
            <div v-else class="muted">记录不存在（未跑门禁或报告已清理）</div>
          </el-collapse-item>
          <el-collapse-item title="巡检任务摘要" name="inspect">
            <template v-if="detail.inspectSummary">
              <div class="kv"><span>任务</span><b>#{{ detail.inspectSummary.taskId }} {{ detail.inspectSummary.taskName }}</b></div>
              <div class="kv"><span>结果</span><b>{{ detail.inspectSummary.pagePass || 0 }}/{{ detail.inspectSummary.pageTotal || 0 }} 页 PASS · console {{ detail.inspectSummary.consoleErr || 0 }} · 空表 {{ detail.inspectSummary.emptyTable || 0 }} · 视觉 {{ detail.inspectSummary.visualBreak || 0 }}</b></div>
              <div class="kv"><span>目标</span><b>{{ detail.inspectSummary.baseUrl }}</b></div>
              <div class="muted hint">页面明细与截图证据在「截图验收」看板查看</div>
            </template>
            <div v-else class="muted">未绑定巡检任务</div>
          </el-collapse-item>
          <el-collapse-item title="签名留痕" name="sign">
            <template v-if="detail.signature">
              <div class="kv"><span>结论</span><b><el-tag size="mini" :type="detail.signature.conclusion === 'PASS' ? 'success' : 'danger'">{{ detail.signature.conclusion }}</el-tag></b></div>
              <div class="kv"><span>签名人</span><b>{{ detail.signature.signBy }} · {{ detail.signature.signTime }}</b></div>
              <div class="kv" v-if="detail.signature.opinion"><span>备注</span><b>{{ detail.signature.opinion }}</b></div>
            </template>
            <div v-else class="muted">未签名</div>
          </el-collapse-item>
        </el-collapse>

        <div class="detail-actions">
          <el-button size="small" type="primary" :disabled="terminal(detail)" :loading="acting" @click="gate(detail)">跑门禁</el-button>
          <el-button size="small" :disabled="detail.status !== 'GATE_PASS' && detail.status !== 'INSPECT_PASS'" :loading="acting" @click="inspect(detail)">跑巡检</el-button>
          <el-button size="small" type="danger" plain :disabled="terminal(detail)" @click="openSign(detail)">签名</el-button>
        </div>
      </div>
    </el-drawer>

    <!-- 签名 -->
    <el-dialog title="验收签名" v-model="signVisible" width="460px" append-to-body>
      <el-form label-width="80px" size="small">
        <el-form-item label="结论" required>
          <el-radio-group v-model="signForm.conclusion">
            <el-radio label="PASS">PASS 同意出厂</el-radio>
            <el-radio label="REJECT">REJECT 驳回</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="signForm.opinion" type="textarea" :rows="3" maxlength="1000" placeholder="验收意见（PASS 要求门禁+巡检双通过）" />
        </el-form-item>
        <el-form-item label="签名人">
          <el-input v-model="signForm.signBy" maxlength="64" placeholder="默认 admin" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="signVisible = false">取消</el-button>
        <el-button size="small" type="primary" :loading="acting" @click="doSign">确认签名</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script>
import { chainPage, chainDetail, createChain, runGate, runInspect, signChain, releaseOverview } from '@/api/release'
import { listProject } from '@/api/gen'

/** 链状态穷举映射（后端 GenReleaseChain.STATUS_* 全集） */
const CHAIN_STATUS = {
  INIT: '待门禁',
  GATE_FAIL: '门禁未过',
  GATE_PASS: '待巡检',
  INSPECT_PASS: '待签名',
  SIGNED: '已出厂',
  REJECTED: '已驳回'
}

export default {
  name: 'GenRelease',
  data() {
    return {
      CHAIN_STATUS,
      overview: {},
      projects: [],
      projectId: null,
      query: { pageNum: 1, pageSize: 10, status: '' },
      chains: [],
      total: 0,
      loading: false,
      createVisible: false,
      creating: false,
      createForm: { projectId: null, chainName: '', tableIds: '' },
      detailVisible: false,
      detail: null,
      openPanels: ['gate', 'inspect', 'sign'],
      signVisible: false,
      signForm: { conclusion: 'PASS', opinion: '', signBy: '' },
      acting: false
    }
  },
  created() {
    listProject().then(res => { this.projects = res.data || [] })
    this.reload()
  },
  methods: {
    reload() {
      releaseOverview(this.projectId).then(res => { this.overview = res.data || {} })
      this.loadChains()
    },
    loadChains() {
      this.loading = true
      const data = { pageNum: this.query.pageNum, pageSize: this.query.pageSize, status: this.query.status || undefined }
      if (this.projectId) data.projectId = this.projectId
      chainPage(data).then(res => {
        const page = res.data || {}
        this.chains = page.records || []
        this.total = page.total || 0
      }).finally(() => { this.loading = false })
    },
    statusTag(status) {
      if (status === 'SIGNED' || status === 'INSPECT_PASS') return 'success'
      if (status === 'GATE_FAIL' || status === 'REJECTED') return 'danger'
      if (status === 'GATE_PASS') return 'primary'
      return 'info'
    },
    terminal(row) {
      return row.status === 'SIGNED' || row.status === 'REJECTED'
    },
    dotClass(row, stage) {
      const s = row.status
      if (stage === 'gate') {
        if (s === 'GATE_FAIL') return 'dot-fail'
        if (s === 'INIT') return 'dot-idle'
        return 'dot-pass'
      }
      if (stage === 'inspect') {
        if (s === 'INIT' || s === 'GATE_FAIL') return 'dot-idle'
        if (s === 'INSPECT_PASS') return 'dot-pass'
        if (s === 'GATE_PASS') return row.inspectStatus === 'FAIL' ? 'dot-fail' : 'dot-idle'
        return 'dot-pass'
      }
      if (s === 'SIGNED') return 'dot-pass'
      if (s === 'REJECTED') return 'dot-fail'
      return 'dot-idle'
    },
    stepActive(detail) {
      const s = detail.status
      if (s === 'INIT') return 0
      if (s === 'GATE_FAIL' || s === 'GATE_PASS') return 1
      if (s === 'INSPECT_PASS') return 2
      return 3
    },
    stepStatus(detail) {
      if (detail.status === 'GATE_FAIL' || detail.status === 'REJECTED') return 'error'
      if (detail.status === 'SIGNED') return 'success'
      return 'process'
    },
    openCreate() {
      this.createForm = { projectId: this.projectId, chainName: '', tableIds: '' }
      this.createVisible = true
    },
    doCreate() {
      if (!this.createForm.projectId) { this.$message.warning('请选择项目'); return }
      if (!this.createForm.chainName) { this.$message.warning('请填写链名称'); return }
      this.creating = true
      const tableIds = (this.createForm.tableIds || '').split(',').map(s => s.trim()).filter(Boolean)
      createChain({
        projectId: this.createForm.projectId,
        chainName: this.createForm.chainName,
        tableIds
      }).then(res => {
        this.$message.success('链已创建 #' + res.data)
        this.createVisible = false
        this.projectId = this.createForm.projectId
        this.reload()
      }).finally(() => { this.creating = false })
    },
    openDetail(row) {
      chainDetail(row.id).then(res => {
        this.detail = res.data
        this.detailVisible = true
      })
    },
    gate(row) {
      this.acting = true
      runGate(row.id).then(res => {
        const gate = (res.data && res.data.gate) || {}
        if (gate.blocked) {
          this.$message.error('门禁拦截：' + gate.blockerCount + ' 个 BLOCKER（报告 #' + gate.reportId + '）')
        } else {
          this.$message.success('门禁通过：' + (gate.fileCount || 0) + ' 文件 / ' + (gate.ruleCount || 0) + ' 规则')
        }
        this.refreshRow(row.id)
      }).finally(() => { this.acting = false })
    },
    inspect(row) {
      this.acting = true
      runInspect(row.id, {}).then(res => {
        const inspect = (res.data && res.data.inspect) || {}
        if (inspect.status === 'FAILED' || (res.data.chain || {}).inspectStatus === 'PENDING') {
          this.$message.warning('巡检执行失败，链保持待重试')
        } else if ((res.data.chain || {}).inspectStatus === 'PASS') {
          this.$message.success('巡检通过：' + (inspect.pagePass || 0) + '/' + (inspect.pageTotal || 0) + ' 页全 PASS')
        } else {
          this.$message.warning('巡检未通过：失败页 ' + (inspect.pageFail || 0))
        }
        this.refreshRow(row.id)
      }).finally(() => { this.acting = false })
    },
    refreshRow(id) {
      chainDetail(id).then(res => {
        this.detail = res.data
        this.reload()
      })
    },
    openSign(row) {
      this.signForm = { conclusion: row.status === 'INSPECT_PASS' ? 'PASS' : 'REJECT', opinion: '', signBy: '' }
      this.signVisible = true
      if (!this.detail || this.detail.id !== row.id) {
        chainDetail(row.id).then(res => { this.detail = res.data })
      }
    },
    doSign() {
      if (!this.detail) return
      this.acting = true
      signChain(this.detail.id, {
        conclusion: this.signForm.conclusion,
        opinion: this.signForm.opinion,
        signBy: this.signForm.signBy || undefined
      }).then(res => {
        this.$message.success('签名完成 #' + res.data)
        this.signVisible = false
        this.refreshRow(this.detail.id)
      }).finally(() => { this.acting = false })
    }
  }
}
</script>

<style scoped>
.page-head { display: flex; align-items: baseline; gap: 10px; margin-bottom: 12px; }
.page-title { font-size: 16px; font-weight: 600; color: var(--cg-text-primary, var(--cg-text)); }
.page-desc { font-size: 12px; color: var(--cg-text-secondary, var(--cg-text-secondary)); }
.spacer { flex: 1; }
.stats { margin-bottom: 12px; }
.stat-k { font-size: 12px; color: var(--cg-text-secondary, var(--cg-text-secondary)); }
.stat-v { font-size: 22px; font-weight: 600; margin: 4px 0 2px; color: var(--cg-text-primary, var(--cg-text)); }
.stat-sub { font-size: 11px; color: var(--cg-text-secondary, var(--cg-text-secondary)); }
.stat-v.ok { color: var(--cg-success, var(--cg-success)); }
.stat-v.bad { color: var(--cg-danger, var(--cg-danger)); }
.filter-card { margin-bottom: 12px; }
.filter-card .label { font-size: 12px; color: var(--cg-text-secondary, var(--cg-text-secondary)); margin: 0 6px 0 12px; }
.filter-card .label:first-child { margin-left: 0; }
.sel { width: 180px; }
.sel-sm { width: 130px; margin-right: 8px; }
.pager { margin-top: 10px; text-align: right; }
.muted { color: var(--cg-text-secondary, var(--cg-text-secondary)); font-size: 12px; }
.bad { color: var(--cg-danger, var(--cg-danger)); font-weight: 600; }
.gate-dot { display: inline-block; width: 8px; height: 8px; border-radius: 50%; margin-right: 3px; }
.dot-pass { background: var(--cg-success, var(--cg-success)); }
.dot-fail { background: var(--cg-danger, var(--cg-danger)); }
.dot-idle { background: var(--cg-border, var(--cg-border)); }
.dot-label { font-size: 11px; color: var(--cg-text-secondary, var(--cg-text-secondary)); margin-right: 10px; }
.detail-body { padding: 0 16px 16px; }
.detail-head { display: flex; align-items: center; gap: 8px; margin-top: 4px; }
.detail-name { font-size: 15px; font-weight: 600; color: var(--cg-text-primary, var(--cg-text)); }
.detail-sub { font-size: 12px; color: var(--cg-text-secondary, var(--cg-text-secondary)); margin: 6px 0; }
.steps { margin: 14px 0; }
.last-msg { margin-bottom: 10px; }
.kv { display: flex; gap: 8px; font-size: 12px; margin: 6px 0; }
.kv span { color: var(--cg-text-secondary, var(--cg-text-secondary)); flex: 0 0 48px; }
.kv b { color: var(--cg-text-primary, var(--cg-text)); font-weight: 500; }
.hint { margin-top: 4px; }
.detail-actions { margin-top: 14px; display: flex; gap: 8px; }
</style>
