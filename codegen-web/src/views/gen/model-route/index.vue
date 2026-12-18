<template>
  <div class="app-container">
    <div class="page-head">
      <span class="page-title">本地模型路由与降本</span>
      <span class="page-desc">敏感项目全程本地 · 健康探活 · 离线降级 · Token 成本核算</span>
      <div class="spacer" />
      <el-button size="small" @click="openProvider"><el-icon><Plus /></el-icon>新增 Provider</el-button>
      <el-button size="small" type="primary" @click="openPolicy"><el-icon><Setting /></el-icon>配置策略</el-button>
    </div>

    <el-alert type="warning" :closable="false" show-icon class="tip">
      硬规则：敏感项目（is_sensitive=1）只允许 LOCAL provider，决策日志 outbound=false 留证；云端不可用时自动降级本地，不中断交付。API Key 只写不回显。
    </el-alert>

    <el-row :gutter="12" class="stats">
      <el-col :span="6"><el-card shadow="never"><div class="stat-k">本月成本（估算）</div><div class="stat-v warn">¥{{ overview.monthCost || 0 }}</div><div class="stat-sub">{{ overview.callCount || 0 }} 次决策</div></el-card></el-col>
      <el-col :span="6"><el-card shadow="never"><div class="stat-k">调用次数</div><div class="stat-v blue">{{ overview.callCount || 0 }}</div><div class="stat-sub">成功 {{ overview.successCount || 0 }} / 失败 {{ overview.failCount || 0 }}</div></el-card></el-col>
      <el-col :span="6"><el-card shadow="never"><div class="stat-k">本地占比</div><div class="stat-v ok">{{ overview.localRatio || 0 }}%</div><div class="stat-sub">本地调用 / 总调用</div></el-card></el-col>
      <el-col :span="6"><el-card shadow="never"><div class="stat-k">敏感项目</div><div class="stat-v">{{ overview.sensitiveCount || 0 }}</div><div class="stat-sub">全程未出内网 ✓</div></el-card></el-col>
    </el-row>

    <el-row :gutter="12" class="split">
      <el-col :span="12">
        <el-card shadow="never">
          <template #header><div><span>Provider 列表</span></div></template>
          <el-table :data="providers" size="small" border :row-key="r => String(r.id)">
            <el-table-column label="名称 / 类型" min-width="220" show-overflow-tooltip>
              <template #default="s">
                <span class="dot" :class="healthDot(s.row.healthStatus)" />{{ s.row.providerName }}
                <el-tag size="mini" :type="s.row.providerType === 'LOCAL' ? 'success' : ''">{{ s.row.providerType }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="modelName" label="模型" min-width="130" show-overflow-tooltip />
            <el-table-column label="单价(入/出)" width="118"><template #default="s">¥{{ s.row.priceInputPerK }}/¥{{ s.row.priceOutputPerK }}</template></el-table-column>
            <el-table-column prop="priority" label="优先级" width="70" />
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="s">
                <el-button type="text" size="mini" @click="health(s.row)">探活</el-button>
                <el-button type="text" size="mini" @click="toggle(s.row)">{{ s.row.enabled === 1 ? '停用' : '启用' }}</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="hint">🔒 API Key 只写不回显，列表/详情恒为 null</div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="never">
          <template #header><div><span>项目路由策略 + 决策试验台</span></div></template>
          <el-table :data="policies" size="small" border>
            <el-table-column label="项目" width="90"><template #default="s">项目 {{ s.row.projectId }}</template></el-table-column>
            <el-table-column label="模式" width="106"><template #default="s"><el-tag size="mini" :type="s.row.mode === 'LOCAL_ONLY' ? 'success' : ''">{{ s.row.mode }}</el-tag></template></el-table-column>
            <el-table-column label="敏感" width="62"><template #default="s"><el-tag size="mini" :type="s.row.sensitive === 1 ? 'danger' : 'info'">{{ s.row.sensitive === 1 ? '是' : '否' }}</el-tag></template></el-table-column>
            <el-table-column label="主 / 备" min-width="150"><template #default="s">{{ s.row.primaryProvider }} / {{ s.row.fallbackProvider || '—' }}</template></el-table-column>
            <el-table-column label="日预算" width="92"><template #default="s">{{ s.row.dailyTokenBudget ? s.row.dailyTokenBudget.toLocaleString() : '不限' }}</template></el-table-column>
          </el-table>
          <div class="trybox">
            <span class="label">决策试验</span>
            <el-select v-model="tryProject" size="small" class="sel"><el-option v-for="p in policies" :key="p.projectId" :label="'项目 ' + p.projectId" :value="p.projectId" /></el-select>
            <el-input v-model="tryTokens" size="small" class="tk" placeholder="预估 token" />
            <el-button size="small" type="primary" @click="doDecide"><el-icon><Search /></el-icon>决策</el-button>
          </div>
          <pre class="reason">{{ decisionText }}</pre>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="log-card">
      <template #header>
        <div>
          <span>路由决策日志</span>
          <el-radio-group v-model="logType" size="mini" class="tabs" @change="loadLogs">
            <el-radio-button label="">全部</el-radio-button>
            <el-radio-button label="LOCAL">LOCAL</el-radio-button>
            <el-radio-button label="CLOUD">CLOUD</el-radio-button>
          </el-radio-group>
        </div>
      </template>
      <el-table :data="logs" size="small" border v-loading="logLoading" :row-key="r => String(r.id)">
        <el-table-column label="ID" width="92"><template #default="s">#{{ s.row.id }}</template></el-table-column>
        <el-table-column prop="projectId" label="项目" width="62" />
        <el-table-column prop="taskType" label="任务" width="92" />
        <el-table-column label="选中 Provider" width="130"><template #default="s"><el-tag size="mini" :type="s.row.providerType === 'LOCAL' ? 'success' : 'warning'">{{ s.row.selectedProvider }}</el-tag></template></el-table-column>
        <el-table-column label="Token" width="106"><template #default="s">{{ s.row.promptTokens }}/{{ s.row.completionTokens }}</template></el-table-column>
        <el-table-column label="成本" width="82"><template #default="s">¥{{ s.row.cost }}</template></el-table-column>
        <el-table-column label="出内网" width="78"><template #default="s"><el-tag size="mini" :type="s.row.outbound === 1 ? 'warning' : 'success'">{{ s.row.outbound === 1 ? '是' : '否' }}</el-tag></template></el-table-column>
        <el-table-column label="结果" width="78"><template #default="s"><el-tag size="mini" :type="s.row.success === 1 ? 'success' : 'danger'">{{ s.row.success === 1 ? '成功' : '失败' }}</el-tag></template></el-table-column>
        <el-table-column prop="latencyMs" label="耗时ms" width="86" />
        <el-table-column label="决策理由" min-width="200" show-overflow-tooltip><template #default="s"><span class="link" @click="showReason(s.row)">{{ s.row.candidates }}</span></template></el-table-column>
      </el-table>
      <el-pagination class="pager" background layout="total, prev, pager, next" :current-page="logQuery.pageNum"
        :page-size="logQuery.pageSize" :total="logTotal" @current-change="p => { logQuery.pageNum = p; loadLogs() }" />
    </el-card>

    <!-- Provider 弹窗 -->
    <el-dialog :title="providerForm.id ? '修改 Provider' : '新增 Provider'" v-model="providerDialog" width="540px">
      <el-form :model="providerForm" label-width="110px" size="small">
        <el-form-item label="编码"><el-input v-model="providerForm.providerCode" :disabled="!!providerForm.id" /></el-form-item>
        <el-form-item label="名称"><el-input v-model="providerForm.providerName" /></el-form-item>
        <el-form-item label="类型"><el-select v-model="providerForm.providerType" style="width:100%"><el-option label="本地 LOCAL" value="LOCAL" /><el-option label="云端 CLOUD" value="CLOUD" /></el-select></el-form-item>
        <el-form-item label="端点"><el-input v-model="providerForm.baseUrl" placeholder="http://127.0.0.1:11434/v1" /></el-form-item>
        <el-form-item label="模型"><el-input v-model="providerForm.modelName" /></el-form-item>
        <el-form-item label="API Key"><el-input v-model="providerForm.apiKey" type="password" placeholder="留空表示保留原值；只写不回显" /></el-form-item>
        <el-form-item label="输入单价/千"><el-input-number v-model="providerForm.priceInputPerK" :min="0" :precision="6" :step="0.01" /></el-form-item>
        <el-form-item label="输出单价/千"><el-input-number v-model="providerForm.priceOutputPerK" :min="0" :precision="6" :step="0.01" /></el-form-item>
        <el-form-item label="优先级"><el-input-number v-model="providerForm.priority" :min="1" /></el-form-item>
      </el-form>
      <template #footer><div><el-button size="small" @click="providerDialog = false">取消</el-button><el-button size="small" type="primary" @click="submitProvider">保存</el-button></div></template>
    </el-dialog>

    <!-- 策略弹窗 -->
    <el-dialog title="配置项目路由策略" v-model="policyDialog" width="520px">
      <el-form :model="policyForm" label-width="110px" size="small">
        <el-form-item label="项目 ID"><el-input-number v-model="policyForm.projectId" :min="1" /></el-form-item>
        <el-form-item label="模式"><el-select v-model="policyForm.mode" style="width:100%"><el-option label="AUTO 自动" value="AUTO" /><el-option label="LOCAL_ONLY 仅本地" value="LOCAL_ONLY" /><el-option label="CLOUD_ONLY 仅云端" value="CLOUD_ONLY" /></el-select></el-form-item>
        <el-form-item label="敏感项目"><el-switch v-model="policyForm.sensitiveBool" active-text="强制本地" /></el-form-item>
        <el-form-item label="主 Provider"><el-input v-model="policyForm.primaryProvider" /></el-form-item>
        <el-form-item label="备 Provider"><el-input v-model="policyForm.fallbackProvider" /></el-form-item>
        <el-form-item label="日 token 预算"><el-input-number v-model="policyForm.dailyTokenBudget" :min="0" :step="10000" /></el-form-item>
      </el-form>
      <template #footer><div><el-button size="small" @click="policyDialog = false">取消</el-button><el-button size="small" type="primary" @click="submitPolicy">保存</el-button></div></template>
    </el-dialog>
  </div>
</template>

<script>
import {
  providerPage, saveProvider, updateProvider, toggleProvider, healthProvider,
  policyPage, savePolicy, decide, logPage, dashboard
} from '@/api/modelRoute'

export default {
  name: 'GenModelRoute',
  data() {
    return {
      overview: {}, providers: [], policies: [], logs: [], logTotal: 0,
      logLoading: false, logType: '', tryProject: null, tryTokens: 2000,
      decisionText: '点击「决策」查看路由决策链…',
      logQuery: { pageNum: 1, pageSize: 10 },
      providerDialog: false, providerForm: {}, policyDialog: false, policyForm: {}
    }
  },
  created() { this.reload() },
  methods: {
    reload() {
      dashboard().then(r => { this.overview = r.data || {} })
      providerPage({ pageNum: 1, pageSize: 50 }).then(r => { this.providers = (r.data && r.data.records) || [] })
      policyPage({ pageNum: 1, pageSize: 50 }).then(r => {
        this.policies = (r.data && r.data.records) || []
        if (!this.tryProject && this.policies.length) this.tryProject = this.policies[0].projectId
      })
      this.loadLogs()
    },
    loadLogs() {
      this.logLoading = true
      logPage({ ...this.logQuery, providerType: this.logType }).then(r => {
        this.logs = (r.data && r.data.records) || []
        this.logTotal = (r.data && r.data.total) || 0
        this.logLoading = false
      }).catch(() => { this.logLoading = false })
    },
    healthDot(status) { return status === 'HEALTHY' ? 'up' : status === 'UNHEALTHY' ? 'down' : 'unknown' },
    health(row) {
      healthProvider(row.id).then(r => {
        const h = r.data || {}
        this.$message[h.status === 'HEALTHY' ? 'success' : 'warning'](row.providerName + '：' + h.status + '（' + h.latencyMs + 'ms）')
        this.reload()
      })
    },
    toggle(row) {
      toggleProvider(row.id, row.enabled === 1 ? false : true).then(() => { this.$message.success('已切换'); this.reload() })
    },
    doDecide() {
      if (!this.tryProject) { this.$message.warning('请先配置项目策略'); return }
      decide({ projectId: this.tryProject, taskType: 'modeling', estimatedTokens: Number(this.tryTokens) || 0 }).then(r => {
        const d = r.data || {}
        this.decisionText = 'provider: ' + d.providerCode + ' (' + d.providerType + ')\n' +
          'reason: ' + d.reasonChain + '\n' +
          'sensitive: ' + d.sensitive + ' · outbound: ' + d.outbound +
          ' · budgetExceeded: ' + d.budgetExceeded + ' · overridden: ' + d.overridden +
          (d.fallbackFrom ? '\nfallbackFrom: ' + d.fallbackFrom : '')
      }).catch(e => { this.decisionText = '决策失败：' + (e.message || '未知错误') })
    },
    showReason(row) { this.$msgbox.alert(row.candidates || '（无）', '决策理由链') },
    openProvider() { this.providerForm = { providerType: 'LOCAL', priority: 100, priceInputPerK: 0, priceOutputPerK: 0, timeoutSeconds: 600, enabled: 1 }; this.providerDialog = true },
    submitProvider() {
      const f = this.providerForm
      const api = f.id ? updateProvider(f.id, f) : saveProvider(f)
      api.then(() => { this.$message.success('已保存'); this.providerDialog = false; this.reload() })
    },
    openPolicy() { this.policyForm = { mode: 'AUTO', sensitiveBool: false, dailyTokenBudget: 0 }; this.policyDialog = true },
    submitPolicy() {
      const f = this.policyForm
      savePolicy({ projectId: Number(f.projectId), mode: f.mode, sensitive: f.sensitiveBool ? 1 : 0,
        primaryProvider: f.primaryProvider, fallbackProvider: f.fallbackProvider,
        dailyTokenBudget: Number(f.dailyTokenBudget) || 0, enabled: 1 })
        .then(() => { this.$message.success('策略已保存'); this.policyDialog = false; this.reload() })
    }
  }
}
</script>

<style scoped>
.page-head{display:flex;align-items:center;gap:10px;margin-bottom:12px}
.page-title{font-size:17px;font-weight:700;color:var(--cg-text)}
.page-desc{font-size:12px;color:var(--cg-text-secondary)}
.spacer{flex:1}
.tip{margin-bottom:12px}
.stats{margin-bottom:12px}
.stat-k{font-size:11px;color:var(--cg-text-secondary)}
.stat-v{font-size:22px;font-weight:700;margin:3px 0}
.stat-v.ok{color:var(--cg-success)}.stat-v.blue{color:var(--cg-primary)}.stat-v.warn{color:var(--cg-warning)}
.stat-sub{font-size:10px;color:var(--cg-text-secondary)}
.split{margin-bottom:12px}
.dot{display:inline-block;width:7px;height:7px;border-radius:50%;margin-right:6px;background:var(--cg-text-placeholder)}
.dot.up{background:var(--cg-success)}.dot.down{background:var(--cg-danger)}.dot.unknown{background:var(--cg-warning)}
.hint{font-size:10px;color:var(--cg-text-secondary);margin-top:8px}
.trybox{display:flex;align-items:center;gap:8px;margin-top:12px}
.label{font-size:11px;color:var(--cg-text-secondary)}
.sel{width:120px}.tk{width:110px}
.reason{background:var(--cg-bg-page);border:1px solid var(--cg-border-light);border-radius:4px;padding:9px 11px;font-size:11px;color:var(--cg-text-regular);white-space:pre-wrap;line-height:1.6;margin-top:8px;min-height:64px}
.tabs{float:right}
.link{color:var(--cg-primary);cursor:pointer}
.pager{margin-top:12px;text-align:right}
</style>
