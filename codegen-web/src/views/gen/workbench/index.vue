<template>
  <div class="app-container">
    <div class="page-head">
      <div class="ph-left">
        <span class="page-title">AI 生成工作台</span>
        <span class="page-desc">全流程编排 · 3 人工卡点 · 团队协作 · 交付看板</span>
      </div>
      <div class="spacer" />
      <el-button size="small" type="primary" @click="openCreate"><el-icon><Plus /></el-icon>新建运行</el-button>
    </div>

    <!-- 长 alert → 可扫读状态链；3 个人工卡点用橙色标记 -->
    <div class="statebar">
      <div class="state-lead"><span class="state-dot"></span>编排链就绪</div>
      <div class="chain">
        <span class="chain-node">Spec</span><span class="chain-sep">→</span>
        <span class="chain-node gate">护栏</span><span class="chain-sep">→</span>
        <span class="chain-node">生成</span><span class="chain-sep">→</span>
        <span class="chain-node">后处理</span><span class="chain-sep">→</span>
        <span class="chain-node gate">质量门禁</span><span class="chain-sep">→</span>
        <span class="chain-node">截图验收</span><span class="chain-sep">→</span>
        <span class="chain-node">Converge</span><span class="chain-sep">→</span>
        <span class="chain-node gate">验收签名</span>
      </div>
      <div class="state-tail">门禁命中 BLOCKER 自动暂停等复核</div>
    </div>

    <!-- 6 指标卡 → 无阴影数字带；状态用色点+文字双编码 -->
    <div class="metrics">
      <div class="metric"><div class="mk">运行总数</div><div class="mv">{{ d.runTotal || 0 }}</div><div class="ms">成功 <b>{{ d.runSuccess || 0 }}</b> / 失败 <b>{{ d.runFailed || 0 }}</b></div></div>
      <div class="metric"><div class="mk">进行中 / 等人工</div><div class="mv"><span class="blue">{{ d.runRunning || 0 }}</span> <span class="slash">/</span> <span class="warn">{{ d.runWaiting || 0 }}</span></div><div class="ms">WAIT_* 态需人工介入</div></div>
      <div class="metric"><div class="mk">人工卡点触发</div><div class="mv">{{ d.humanGateHits || 0 }}</div><div class="ms">护栏 + 门禁 + 签名</div></div>
      <div class="metric"><div class="mk">平均复用率</div><div class="mv ok">{{ d.reuseRate || 0 }}%</div><div class="ms">基准 <b>{{ d.baselineManDay }}</b> 人日</div></div>
      <div class="metric"><div class="mk">评审评论</div><div class="mv">{{ d.commentTotal || 0 }}</div><div class="ms">未解决 <b>{{ d.commentOpen || 0 }}</b></div></div>
      <div class="metric"><div class="mk">授权</div><div class="mv license" :class="lic.status === 'ACTIVE' ? 'ok' : 'warn'">{{ lic.plan === 'ENTERPRISE' ? '企业版' : lic.plan }}</div><div class="ms">{{ lic.status }} · 席位 <b>{{ lic.seatsUsed }}/{{ lic.seatsTotal }}</b></div></div>
    </div>

    <el-tabs v-model="tab" type="card" class="tabs">
      <!-- ============ 编排运行 ============ -->
      <el-tab-pane label="编排运行" name="runs">
        <el-table :data="runs" size="small" border :row-key="r => String(r.id)" @row-click="openDetail">
          <el-table-column label="运行号 / 名称" min-width="230">
            <template #default="s"><b>{{ s.row.runNo }}</b><div class="sub">{{ s.row.runName }}</div></template>
          </el-table-column>
          <el-table-column label="状态" width="110">
            <template #default="s"><span class="run-badge" :class="statusClass(s.row.status)"><span class="badge-dot"></span>{{ statusText(s.row.status) }}</span></template>
          </el-table-column>
          <el-table-column prop="currentStage" label="当前阶段" width="100" />
          <el-table-column prop="manDayUsed" label="人日" width="70" />
          <el-table-column prop="lastMsg" label="最近回显" min-width="240" show-overflow-tooltip />
          <el-table-column label="操作" width="130" fixed="right">
            <template #default="s">
              <el-button type="text" size="mini" @click.stop="openDetail(s.row)">详情</el-button>
              <el-button v-if="canStop(s.row.status)" type="text" size="mini" class="danger-text" @click.stop="doStop(s.row)">停止</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- ============ 评审协作 ============ -->
      <el-tab-pane label="评审协作" name="review">
        <div class="review-bar">
          <el-select v-model="reviewRunId" size="small" class="sel" placeholder="选择运行">
            <el-option v-for="r in runs" :key="r.id" :label="r.runNo + ' ' + r.runName" :value="r.id" />
          </el-select>
          <el-button size="small" type="primary" @click="commentBox = '' ; openComment()"><el-icon><Plus /></el-icon>发表评论</el-button>
        </div>
        <el-timeline class="comments">
          <el-timeline-item v-for="c in comments" :key="c.id" :timestamp="c.authorName + ' · ' + c.moduleName" :type="c.status === 'RESOLVED' ? 'success' : (c.status === 'SENT' ? 'primary' : 'warning')">
            <div class="c-head">
              <el-tag size="mini" :type="c.status === 'RESOLVED' ? 'success' : (c.status === 'SENT' ? '' : 'warning')">{{ c.status }}</el-tag>
              <span v-if="c.quoteFile" class="quote-file">{{ c.quoteFile }}</span>
              <div class="spacer" />
              <el-button v-if="c.status === 'OPEN'" type="text" size="mini" @click="doSendBack(c)">回发 Agent</el-button>
              <el-button v-if="c.status !== 'RESOLVED'" type="text" size="mini" @click="doResolve(c)">已解决</el-button>
            </div>
            <div class="c-content">{{ c.content }}</div>
            <div v-if="c.quoteSnippet" class="c-quote"><pre>{{ c.quoteSnippet }}</pre></div>
            <div v-if="c.agentReply" class="c-reply">🤖 Agent：{{ c.agentReply }}</div>
            <div v-if="c.mentions" class="c-mentions">@{{ c.mentions }}</div>
          </el-timeline-item>
        </el-timeline>
        <el-empty v-if="!comments.length" description="选择运行后查看评审流" />
      </el-tab-pane>

      <!-- ============ 团队与授权 ============ -->
      <el-tab-pane label="团队与授权" name="team">
        <el-row :gutter="12">
          <el-col :span="14">
            <el-card shadow="never">
              <template #header><div><span>团队成员</span></div></template>
              <el-table :data="team" size="small" border>
                <el-table-column prop="memberName" label="成员" width="110" />
                <el-table-column label="角色" width="110">
                  <template #default="s"><el-tag size="mini" :type="s.row.roleCode === 'OWNER' ? 'danger' : (s.row.roleCode === 'REVIEWER' ? 'warning' : 'info')">{{ s.row.roleCode }}</el-tag></template>
                </el-table-column>
                <el-table-column prop="permSummary" label="权限" min-width="150" />
                <el-table-column prop="activityDesc" label="本月活动" min-width="150" />
              </el-table>
            </el-card>
          </el-col>
          <el-col :span="10">
            <el-card shadow="never">
              <template #header><div><span>企业授权 License</span></div></template>
              <div class="lic-row"><span>授权主体</span><b>{{ lic.holder }}</b></div>
              <div class="lic-row"><span>授权密钥</span><code>{{ lic.licenseKey }}</code></div>
              <div class="lic-row"><span>席位</span><b>{{ lic.seatsUsed }} / {{ lic.seatsTotal }}</b></div>
              <div class="lic-row"><span>有效期</span><span>{{ lic.issuedAt }} ~ {{ lic.expiresAt }}</span></div>
              <div class="lic-row"><span>状态</span><el-tag size="mini" :type="lic.status === 'ACTIVE' ? 'success' : 'danger'">{{ lic.status }}</el-tag></div>
              <div class="lic-row"><span>功能包</span><span class="features">{{ lic.features }}</span></div>
            </el-card>
          </el-col>
        </el-row>
      </el-tab-pane>
    </el-tabs>

    <!-- 运行详情抽屉：8 阶段时间线 + 卡点动作 -->
    <el-drawer v-model="detailVisible" size="620px" :title="detail ? detail.runNo + ' · ' + detail.runName : ''">
      <div v-if="detail" class="detail-box">
        <div class="d-status">
          <el-tag :type="statusTag(detail.status)" size="small">{{ statusText(detail.status) }}</el-tag>
          <span class="d-msg">{{ detail.lastMsg }}</span>
        </div>
        <el-steps direction="vertical" :active="activeStep" class="d-steps">
          <el-step v-for="s in detail.stages" :key="s.id" :title="s.stageName" :status="stepStatus(s)">
            <template #description>
              <div :class="['step-msg', isMemoryRecall(s.message) ? 'memory-recall' : '']">{{ s.message }}</div>
              <!-- AI 建议预览：WAIT_HUMAN 卡点后端 agent 生成的 suggestion -->
              <div v-if="s.suggestion" class="ai-suggestion">
                <div class="ai-sug-label">🤖 AI 建议</div>
                <div class="ai-sug-body">{{ s.suggestion }}</div>
              </div>
            </template>
          </el-step>
        </el-steps>
        <div class="d-actions">
          <template v-if="detail.status === 'WAIT_GUARD'">
            <!-- 护栏卡点：AI 建议两段式 -->
            <div v-if="guardrailSuggestion" class="act-suggestion-box">
              <div class="act-sug-title">🤖 AI 建议：</div>
              <div class="act-sug-text">{{ guardrailSuggestion }}</div>
            </div>
            <el-input v-if="!guardrailSuggestion" v-model="guardRemark" size="small" placeholder="护栏确认备注（可空）" class="act-input" />
            <el-input v-else v-model="guardRemark" size="small" placeholder="改写建议后确认（可直接套用上面的建议）" class="act-input-sug" />
            <el-button v-if="guardrailSuggestion && !guardRemark" size="small" type="success" @click="doApplyGuardSuggestion">确认建议</el-button>
            <el-button size="small" type="primary" @click="doConfirmGuard">确认护栏卡点</el-button>
          </template>
          <template v-else-if="detail.status === 'WAIT_GATE'">
            <!-- 门禁卡点：AI 建议 + BLOCKER/WARN 逐条 -->
            <div v-if="gateSuggestion" class="act-suggestion-box">
              <div class="act-sug-title">🤖 AI 修复建议：</div>
              <div class="act-sug-text">{{ gateSuggestion }}</div>
            </div>
            <el-input v-model="gateRemark" size="small" placeholder="复核备注" class="act-input" />
            <el-button v-if="gateSuggestion && !gateRemark" size="small" type="success" @click="doApplyGateSuggestion">一键套用建议</el-button>
            <el-button size="small" type="primary" @click="doGate('APPROVE')">放行</el-button>
            <el-button size="small" type="danger" @click="doGate('REJECT')">驳回</el-button>
          </template>
          <template v-else-if="detail.status === 'WAIT_SIGN'">
            <!-- 签名卡点：AI 建议 + 验收报告导出 -->
            <div v-if="signSuggestion" class="act-suggestion-box">
              <div class="act-sug-title">🤖 AI 验收建议：</div>
              <div class="act-sug-text">{{ signSuggestion }}</div>
            </div>
            <el-input v-model="signBy" size="small" placeholder="签名人" class="act-input" style="width:120px" />
            <el-input v-model="manDay" size="small" placeholder="人日" class="act-input" style="width:90px" />
            <el-button size="small" @click="doExportReport"><el-icon><Download /></el-icon>验收报告导出</el-button>
            <el-button size="small" type="primary" @click="doSign"><el-icon><Edit /></el-icon>验收签名</el-button>
          </template>
          <template v-else-if="detail.status === 'INIT'">
            <el-button size="small" type="primary" @click="doStart"><el-icon><VideoPlay /></el-icon>启动编排</el-button>
          </template>
        </div>
      </div>
    </el-drawer>

    <!-- 新建运行 -->
    <el-dialog title="新建编排运行" v-model="createVisible" width="560px">
      <el-form size="small" label-width="110px">
        <el-form-item label="运行名称"><el-input v-model="form.runName" placeholder="如：网格化事件处置 · 出厂编排" /></el-form-item>
        <el-form-item label="项目 ID"><el-input v-model.number="form.projectId" /></el-form-item>
        <el-form-item label="流水线 ID"><el-input v-model.number="form.pipelineId" placeholder="可选" /></el-form-item>
        <el-form-item label="门禁表 ID"><el-input v-model="form.tableIds" placeholder="逗号分隔，如 1,2,3（可选）" /></el-form-item>
        <el-form-item label="交付人日"><el-input v-model.number="form.manDayUsed" placeholder="可选，用于复用率统计" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="createVisible = false">取消</el-button>
        <el-button size="small" type="primary" @click="doCreate">创建</el-button>
      </template>
    </el-dialog>

    <!-- 发表评论 -->
    <el-dialog title="发表评审评论" v-model="commentVisible" width="560px">
      <el-form size="small" label-width="90px">
        <el-form-item label="模块"><el-input v-model="cForm.moduleName" /></el-form-item>
        <el-form-item label="评论人"><el-input v-model="cForm.authorName" /></el-form-item>
        <el-form-item label="引用文件"><el-input v-model="cForm.quoteFile" placeholder="如 DispatchServiceImpl.java:45" /></el-form-item>
        <el-form-item label="代码片段"><el-input v-model="cForm.quoteSnippet" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="内容"><el-input v-model="cForm.content" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="@人"><el-input v-model="cForm.mentions" placeholder="逗号分隔" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="commentVisible = false">取消</el-button>
        <el-button size="small" type="primary" @click="doAddComment">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script>
import {
  runPage, runDetail, startRun, confirmGuardrail, approveGate, signRun, stopRun, createRun,
  commentPage, addComment, sendBack, resolveComment, members, dashboard, license, exportReport
} from '@/api/workbench'

const STATUS_TEXT = {
  INIT: '待启动', RUNNING: '编排中', WAIT_GUARD: '等护栏确认', WAIT_GATE: '等门禁复核',
  WAIT_SIGN: '等验收签名', SUCCESS: '交付完成', FAILED: '失败', STOPPED: '已停止'
}

export default {
  name: 'GenWorkbench',
  data() {
    return {
      tab: 'runs',
      d: {},
      lic: {},
      runs: [],
      comments: [],
      team: [],
      reviewRunId: null,
      detailVisible: false,
      detail: null,
      guardRemark: '',
      gateRemark: '',
      signBy: '',
      manDay: '',
      createVisible: false,
      commentVisible: false,
      form: { runName: '', projectId: 1, pipelineId: '', tableIds: '', manDayUsed: '' },
      cForm: { runId: null, moduleName: '', authorName: '', quoteFile: '', quoteSnippet: '', content: '', mentions: '' }
    }
  },
  computed: {
    activeStep() {
      if (!this.detail || !this.detail.stages) return 0
      return this.detail.stages.filter(s => s.status === 'PASS' || s.status === 'SKIPPED').length
    },
    // 三个卡点 stage 的 AI suggestion（后端 agent 生成，V9.37）
    guardrailSuggestion() {
      return this._stageSuggestion('GUARDRAIL')
    },
    gateSuggestion() {
      return this._stageSuggestion('GATE')
    },
    signSuggestion() {
      return this._stageSuggestion('SIGN')
    }
  },
  created() {
    this.loadAll()
  },
  methods: {
    loadAll() {
      dashboard().then(res => { this.d = res.data || {}; this.lic = (res.data && res.data.license) || {} })
      license().then(res => { this.lic = res.data || {} })
      members().then(res => { this.team = res.data || [] })
      this.loadRuns()
    },
    loadRuns() {
      runPage({ pageNum: 1, pageSize: 50 }).then(res => {
        this.runs = (res.data && res.data.records) || []
        if (!this.reviewRunId && this.runs.length) {
          this.reviewRunId = this.runs[0].id
          this.loadComments()
        }
      })
    },
    loadComments() {
      if (!this.reviewRunId) return
      commentPage({ runId: this.reviewRunId, pageNum: 1, pageSize: 100 }).then(res => {
        this.comments = (res.data && res.data.records) || []
      })
    },
    statusTag(s) {
      return { SUCCESS: 'success', FAILED: 'danger', STOPPED: 'info' }[s]
        || (s && s.startsWith('WAIT') ? 'warning' : '')
    },
    // 工程感徽标：色点 + 文字双编码
    statusClass(s) {
      if (s === 'SUCCESS') return 'success'
      if (s === 'FAILED') return 'fail'
      if (s === 'STOPPED') return 'info'
      if (s === 'RUNNING') return 'running'
      if (s && s.startsWith('WAIT')) return 'wait'
      return 'info'
    },
    statusText(s) { return STATUS_TEXT[s] || s },
    stepStatus(s) {
      return { PASS: 'success', FAIL: 'error', SKIPPED: 'wait', WAIT_HUMAN: 'process', RUNNING: 'process', PENDING: 'wait' }[s.status] || 'wait'
    },
    // ============ V9.37 AI 建议辅助方法 ============
    _stageSuggestion(key) {
      if (!this.detail || !this.detail.stages) return null
      const st = this.detail.stages.find(s => s.stageKey === key)
      return (st && st.suggestion) ? st.suggestion : null
    },
    isMemoryRecall(msg) {
      return msg && msg.indexOf('[记忆召回]') === 0
    },
    doApplyGuardSuggestion() {
      if (!this.guardrailSuggestion) return
      this.guardRemark = this.guardrailSuggestion
      this.doConfirmGuard()
    },
    doApplyGateSuggestion() {
      if (!this.gateSuggestion) return
      this.gateRemark = this.gateSuggestion
      this.doGate('APPROVE')
    },
    doExportReport() {
      if (!this.detail) return
      exportReport(this.detail.id).then(res => {
        // blob 类型响应走 request 拦截器时返回的是完整 AxiosResponse，需取 data
        const url = URL.createObjectURL(res.data)
        const a = document.createElement('a')
        a.href = url
        a.download = (this.detail.runNo || 'workbench') + '_验收报告.zip'
        document.body.appendChild(a)
        a.click()
        document.body.removeChild(a)
        URL.revokeObjectURL(url)
        this.$message.success('验收报告已开始下载')
      }).catch(() => {
        this.$message.error('验收报告导出失败')
      })
    },
    canStop(s) { return ['INIT', 'RUNNING', 'WAIT_GUARD', 'WAIT_GATE', 'WAIT_SIGN'].includes(s) },
    openDetail(row) {
      runDetail(row.id).then(res => {
        this.detail = res.data
        this.detailVisible = true
      })
    },
    refreshDetail() {
      if (this.detail) {
        runDetail(this.detail.id).then(res => {
          this.detail = res.data
          this.loadRuns()
          this.loadAll()
        })
      }
    },
    doStart() {
      startRun(this.detail.id).then(() => { this.$message.success('编排已启动'); this.refreshDetail() })
    },
    doConfirmGuard() {
      confirmGuardrail(this.detail.id, this.guardRemark).then(() => { this.$message.success('护栏卡点已确认'); this.refreshDetail() })
    },
    doGate(action) {
      approveGate(this.detail.id, { action, remark: this.gateRemark }).then(() => {
        this.$message.success(action === 'APPROVE' ? '已放行' : '已驳回')
        this.refreshDetail()
      })
    },
    doSign() {
      signRun(this.detail.id, { signBy: this.signBy || '签名人', opinion: '', manDayUsed: this.manDay ? Number(this.manDay) : null })
        .then(() => { this.$message.success('签名交付完成'); this.refreshDetail() })
    },
    doStop(row) {
      this.$confirm('确认停止该运行？未执行阶段将标记跳过', '提示', { type: 'warning' }).then(() => {
        stopRun(row.id).then(() => { this.$message.success('已停止'); this.loadRuns() })
      }).catch(() => {})
    },
    openCreate() { this.createVisible = true },
    doCreate() {
      const payload = {
        runName: this.form.runName,
        projectId: this.form.projectId,
        pipelineId: this.form.pipelineId || null,
        tableIds: this.form.tableIds ? this.form.tableIds.split(',').map(x => Number(x.trim())).filter(x => x > 0) : [],
        manDayUsed: this.form.manDayUsed || null
      }
      createRun(payload).then(() => {
        this.$message.success('运行已创建')
        this.createVisible = false
        this.loadRuns()
      })
    },
    openComment() {
      this.cForm = { runId: this.reviewRunId, moduleName: '', authorName: '', quoteFile: '', quoteSnippet: '', content: '', mentions: '' }
      this.commentVisible = true
    },
    doAddComment() {
      addComment(this.cForm).then(() => { this.$message.success('评论已提交'); this.commentVisible = false; this.loadComments() })
    },
    doSendBack(c) {
      sendBack(c.id).then(res => {
        this.$message.success((res.data && res.data.reply) || '已回发 Agent')
        this.loadComments()
      })
    },
    doResolve(c) {
      resolveComment(c.id).then(() => { this.$message.success('已标记解决'); this.loadComments() })
    }
  }
}
</script>

<style scoped>
/* 克制专业·工程感：分隔线建层级、状态三重编码、等宽只给数据。全部走 --cg-* token。 */
.page-head { display: flex; align-items: flex-start; gap: 16px; margin-bottom: 18px; }
.ph-left { display: flex; flex-direction: column; }
.page-title { font-size: 21px; font-weight: 750; color: var(--cg-text); letter-spacing: -0.3px; }
.page-desc { color: var(--cg-text-secondary); font-size: 12px; margin-top: 6px; }
.spacer { flex: 1; }

/* 状态条：长 alert → 可扫读链路 */
.statebar {
  display: flex; align-items: center; flex-wrap: wrap;
  border: 1px solid var(--cg-border); border-radius: var(--cg-radius);
  background: var(--cg-bg-container); overflow: hidden; margin-bottom: 18px;
}
.state-lead {
  padding: 12px 16px; font-size: 12px; font-weight: 650; color: var(--cg-text);
  border-right: 1px solid var(--cg-border-light); display: flex; align-items: center; gap: 8px; white-space: nowrap;
}
.state-dot { width: 7px; height: 7px; border-radius: 50%; background: var(--cg-success); box-shadow: 0 0 0 3px var(--cg-success-bg); }
.chain { display: flex; flex: 1; align-items: center; flex-wrap: wrap; padding: 10px 16px; gap: 6px; }
.chain-node {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 11px; color: var(--cg-text-secondary);
  border: 1px solid var(--cg-border-light); border-radius: var(--cg-radius-tag);
  padding: 4px 8px; white-space: nowrap;
}
.chain-node.gate { color: var(--cg-warning); border-color: var(--cg-warning); background: var(--cg-warning-bg); }
.chain-sep { color: var(--cg-text-placeholder); font-size: 11px; }
.state-tail { padding: 0 16px; font-size: 11px; color: var(--cg-text-placeholder); white-space: nowrap; }

/* 指标带：无卡片阴影，分隔线切分 */
.metrics {
  display: grid; grid-template-columns: repeat(6, 1fr);
  border: 1px solid var(--cg-border); border-radius: var(--cg-radius);
  background: var(--cg-bg-container); margin-bottom: 22px;
}
.metric { padding: 16px 18px; position: relative; }
.metric + .metric { border-left: 1px solid var(--cg-border-light); }
.mk { font-size: 11px; color: var(--cg-text-secondary); letter-spacing: 0.3px; }
.mv {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 28px; font-weight: 600; color: var(--cg-text);
  margin-top: 10px; line-height: 1; letter-spacing: -1px;
}
.mv.ok { color: var(--cg-success); }
.mv.warn { color: var(--cg-warning); }
.mv.blue { color: var(--cg-primary); }
.mv.license { font-size: 18px; padding-top: 8px; letter-spacing: 0; }
.slash { color: var(--cg-text-placeholder); }
.ms { font-size: 10px; color: var(--cg-text-placeholder); margin-top: 9px; font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace; }
.ms b { color: var(--cg-text-regular); font-weight: 600; }

/* Tabs */
.tabs { margin-bottom: 4px; }

/* 运行表格：状态徽标色点 + 文字双编码 */
.run-badge {
  display: inline-flex; align-items: center; gap: 6px;
  font-size: 11px; border-radius: var(--cg-radius-tag); padding: 4px 9px; font-weight: 600;
}
.badge-dot { width: 6px; height: 6px; border-radius: 50%; background: currentColor; }
.run-badge.running { color: var(--cg-primary); background: var(--cg-primary-soft); }
.run-badge.wait { color: var(--cg-warning); background: var(--cg-warning-bg); }
.run-badge.success { color: var(--cg-success); background: var(--cg-success-bg); }
.run-badge.fail { color: var(--cg-danger); background: var(--cg-danger-bg); }
.run-badge.info { color: var(--cg-info); background: var(--cg-info-bg); }
.sub { color: var(--cg-text-secondary); font-size: 11px; }
.danger-text { color: var(--cg-danger); }

/* 评审协作 / 团队授权 */
.review-bar { display: flex; gap: 8px; margin-bottom: 12px; }
.review-bar .sel { width: 320px; }
.comments { max-height: 520px; overflow-y: auto; padding-right: 8px; }
.c-head { display: flex; align-items: center; gap: 8px; }
.quote-file { color: var(--cg-primary); font-size: 12px; font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace; }
.c-content { margin: 6px 0; white-space: pre-wrap; }
.c-quote pre { background: var(--cg-bg-hover); padding: 6px 10px; border-radius: 4px; font-size: 12px; margin: 0; overflow-x: auto; }
.c-reply { background: var(--cg-primary-soft); padding: 6px 10px; border-radius: 4px; font-size: 12px; margin-top: 6px; }
.c-mentions { color: var(--cg-warning); font-size: 12px; margin-top: 4px; }

/* 详情抽屉 */
.detail-box { padding: 0 16px; }
.d-status { display: flex; align-items: center; gap: 10px; margin-bottom: 14px; }
.d-msg { color: var(--cg-text-regular); font-size: 13px; }
.d-steps { margin: 10px 0 18px; }
.d-steps .step-msg { line-height: 1.6; }
.d-steps .step-msg.memory-recall {
  background: var(--cg-bg-hover); border-left: 3px solid var(--cg-text-placeholder);
  padding: 6px 10px; border-radius: 3px; margin-top: 4px; font-size: 12px; color: var(--cg-text-secondary);
}
.ai-suggestion { background: var(--cg-primary-soft); border: 1px dashed var(--cg-primary); border-radius: 6px; padding: 8px 12px; margin-top: 8px; }
.ai-sug-label { font-size: 12px; color: var(--cg-primary); font-weight: 600; margin-bottom: 4px; }
.ai-sug-body { font-size: 13px; color: var(--cg-text); white-space: pre-wrap; line-height: 1.6; }
.d-actions { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; border-top: 1px solid var(--cg-border-light); padding-top: 14px; }
.act-input { width: 200px; }
.act-input-sug { width: 360px; }
.act-suggestion-box { flex-basis: 100%; background: var(--cg-success-bg); border: 1px solid var(--cg-success); border-radius: 6px; padding: 10px 14px; margin-bottom: 4px; }
.act-sug-title { font-size: 12px; color: var(--cg-success); font-weight: 600; margin-bottom: 4px; }
.act-sug-text { font-size: 13px; color: var(--cg-text); white-space: pre-wrap; line-height: 1.6; }
.lic-row { display: flex; margin-bottom: 10px; font-size: 13px; }
.lic-row > span:first-child { width: 80px; color: var(--cg-text-secondary); flex-shrink: 0; }
.features { color: var(--cg-text-regular); }

@media (max-width: 1200px) { .metrics { grid-template-columns: repeat(3, 1fr); } .metric:nth-child(4) { border-left: none; border-top: 1px solid var(--cg-border-light); } }
</style>
