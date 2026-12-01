<template>
  <div class="app-container">
    <div class="page-head">
      <span class="page-title">AI 生成工作台</span>
      <span class="page-desc">全流程编排 · 3 人工卡点 · 团队协作 · 交付看板</span>
      <div class="spacer" />
      <el-button size="small" icon="el-icon-plus" type="primary" @click="openCreate">新建运行</el-button>
    </div>

    <el-alert type="info" :closable="false" show-icon class="tip">
      编排链：Spec → 护栏 → 生成 → 后处理 → 质量门禁 → 截图验收 → Converge 对账 → 验收签名。护栏/门禁/签名为人工卡点，门禁命中 BLOCKER 自动暂停等复核。
    </el-alert>

    <el-row :gutter="12" class="stats">
      <el-col :span="4"><el-card shadow="never"><div class="stat-k">运行总数</div><div class="stat-v">{{ d.runTotal || 0 }}</div><div class="stat-sub">成功 {{ d.runSuccess || 0 }} / 失败 {{ d.runFailed || 0 }}</div></el-card></el-col>
      <el-col :span="4"><el-card shadow="never"><div class="stat-k">进行中 / 等人工</div><div class="stat-v blue">{{ d.runRunning || 0 }} / <span class="warn">{{ d.runWaiting || 0 }}</span></div><div class="stat-sub">WAIT_* 态需人工介入</div></el-card></el-col>
      <el-col :span="4"><el-card shadow="never"><div class="stat-k">人工卡点触发</div><div class="stat-v">{{ d.humanGateHits || 0 }}</div><div class="stat-sub">护栏+门禁+签名累计</div></el-card></el-col>
      <el-col :span="4"><el-card shadow="never"><div class="stat-k">平均复用率</div><div class="stat-v ok">{{ d.reuseRate || 0 }}%</div><div class="stat-sub">人日 / 基准 {{ d.baselineManDay }} 人日</div></el-card></el-col>
      <el-col :span="4"><el-card shadow="never"><div class="stat-k">评审评论</div><div class="stat-v">{{ d.commentTotal || 0 }}</div><div class="stat-sub">未解决 {{ d.commentOpen || 0 }}</div></el-card></el-col>
      <el-col :span="4"><el-card shadow="never"><div class="stat-k">授权</div><div class="stat-v" :class="lic.status === 'ACTIVE' ? 'ok' : 'warn'">{{ lic.plan === 'ENTERPRISE' ? '企业版' : lic.plan }}</div><div class="stat-sub">{{ lic.status }} · 席位 {{ lic.seatsUsed }}/{{ lic.seatsTotal }} · 至 {{ lic.expiresAt }}</div></el-card></el-col>
    </el-row>

    <el-tabs v-model="tab" type="card" class="tabs">
      <!-- ============ 编排运行 ============ -->
      <el-tab-pane label="编排运行" name="runs">
        <el-table :data="runs" size="small" border :row-key="r => String(r.id)" @row-click="openDetail">
          <el-table-column label="运行号 / 名称" min-width="230">
            <template slot-scope="s"><b>{{ s.row.runNo }}</b><div class="sub">{{ s.row.runName }}</div></template>
          </el-table-column>
          <el-table-column label="状态" width="110">
            <template slot-scope="s"><el-tag size="mini" :type="statusTag(s.row.status)">{{ statusText(s.row.status) }}</el-tag></template>
          </el-table-column>
          <el-table-column prop="currentStage" label="当前阶段" width="100" />
          <el-table-column prop="manDayUsed" label="人日" width="70" />
          <el-table-column prop="lastMsg" label="最近回显" min-width="240" show-overflow-tooltip />
          <el-table-column label="操作" width="130" fixed="right">
            <template slot-scope="s">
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
          <el-button size="small" icon="el-icon-plus" type="primary" @click="commentBox = '' ; openComment()">发表评论</el-button>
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
              <div slot="header"><span>团队成员</span></div>
              <el-table :data="team" size="small" border>
                <el-table-column prop="memberName" label="成员" width="110" />
                <el-table-column label="角色" width="110">
                  <template slot-scope="s"><el-tag size="mini" :type="s.row.roleCode === 'OWNER' ? 'danger' : (s.row.roleCode === 'REVIEWER' ? 'warning' : 'info')">{{ s.row.roleCode }}</el-tag></template>
                </el-table-column>
                <el-table-column prop="permSummary" label="权限" min-width="150" />
                <el-table-column prop="activityDesc" label="本月活动" min-width="150" />
              </el-table>
            </el-card>
          </el-col>
          <el-col :span="10">
            <el-card shadow="never">
              <div slot="header"><span>企业授权 License</span></div>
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
    <el-drawer :visible.sync="detailVisible" size="620px" :title="detail ? detail.runNo + ' · ' + detail.runName : ''">
      <div v-if="detail" class="detail-box">
        <div class="d-status">
          <el-tag :type="statusTag(detail.status)" size="small">{{ statusText(detail.status) }}</el-tag>
          <span class="d-msg">{{ detail.lastMsg }}</span>
        </div>
        <el-steps direction="vertical" :active="activeStep" class="d-steps">
          <el-step v-for="s in detail.stages" :key="s.id" :title="s.stageName" :status="stepStatus(s)" :description="s.message" />
        </el-steps>
        <div class="d-actions">
          <template v-if="detail.status === 'WAIT_GUARD'">
            <el-input v-model="guardRemark" size="small" placeholder="护栏确认备注（可空）" class="act-input" />
            <el-button size="small" type="primary" @click="doConfirmGuard">确认护栏卡点</el-button>
          </template>
          <template v-else-if="detail.status === 'WAIT_GATE'">
            <el-input v-model="gateRemark" size="small" placeholder="复核备注" class="act-input" />
            <el-button size="small" type="primary" @click="doGate('APPROVE')">放行</el-button>
            <el-button size="small" type="danger" @click="doGate('REJECT')">驳回</el-button>
          </template>
          <template v-else-if="detail.status === 'WAIT_SIGN'">
            <el-input v-model="signBy" size="small" placeholder="签名人" class="act-input" style="width:120px" />
            <el-input v-model="manDay" size="small" placeholder="人日" class="act-input" style="width:90px" />
            <el-button size="small" type="primary" icon="el-icon-edit" @click="doSign">验收签名</el-button>
          </template>
          <template v-else-if="detail.status === 'INIT'">
            <el-button size="small" type="primary" icon="el-icon-video-play" @click="doStart">启动编排</el-button>
          </template>
        </div>
      </div>
    </el-drawer>

    <!-- 新建运行 -->
    <el-dialog title="新建编排运行" :visible.sync="createVisible" width="560px">
      <el-form size="small" label-width="110px">
        <el-form-item label="运行名称"><el-input v-model="form.runName" placeholder="如：网格化事件处置 · 出厂编排" /></el-form-item>
        <el-form-item label="项目 ID"><el-input v-model.number="form.projectId" /></el-form-item>
        <el-form-item label="流水线 ID"><el-input v-model.number="form.pipelineId" placeholder="可选" /></el-form-item>
        <el-form-item label="门禁表 ID"><el-input v-model="form.tableIds" placeholder="逗号分隔，如 1,2,3（可选）" /></el-form-item>
        <el-form-item label="交付人日"><el-input v-model.number="form.manDayUsed" placeholder="可选，用于复用率统计" /></el-form-item>
      </el-form>
      <div slot="footer">
        <el-button size="small" @click="createVisible = false">取消</el-button>
        <el-button size="small" type="primary" @click="doCreate">创建</el-button>
      </div>
    </el-dialog>

    <!-- 发表评论 -->
    <el-dialog title="发表评审评论" :visible.sync="commentVisible" width="560px">
      <el-form size="small" label-width="90px">
        <el-form-item label="模块"><el-input v-model="cForm.moduleName" /></el-form-item>
        <el-form-item label="评论人"><el-input v-model="cForm.authorName" /></el-form-item>
        <el-form-item label="引用文件"><el-input v-model="cForm.quoteFile" placeholder="如 DispatchServiceImpl.java:45" /></el-form-item>
        <el-form-item label="代码片段"><el-input v-model="cForm.quoteSnippet" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="内容"><el-input v-model="cForm.content" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="@人"><el-input v-model="cForm.mentions" placeholder="逗号分隔" /></el-form-item>
      </el-form>
      <div slot="footer">
        <el-button size="small" @click="commentVisible = false">取消</el-button>
        <el-button size="small" type="primary" @click="doAddComment">提交</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import {
  runPage, runDetail, startRun, confirmGuardrail, approveGate, signRun, stopRun, createRun,
  commentPage, addComment, sendBack, resolveComment, members, dashboard, license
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
    statusText(s) { return STATUS_TEXT[s] || s },
    stepStatus(s) {
      return { PASS: 'success', FAIL: 'error', SKIPPED: 'wait', WAIT_HUMAN: 'process', RUNNING: 'process', PENDING: 'wait' }[s.status] || 'wait'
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
.page-head { display: flex; align-items: center; margin-bottom: 10px; }
.page-title { font-size: 18px; font-weight: 600; margin-right: 12px; }
.page-desc { color: #909399; font-size: 13px; }
.spacer { flex: 1; }
.tip { margin-bottom: 12px; }
.stats { margin-bottom: 12px; }
.stat-k { color: #909399; font-size: 12px; }
.stat-v { font-size: 22px; font-weight: 600; margin: 4px 0; }
.stat-sub { color: #c0c4cc; font-size: 12px; }
.stat-v.blue { color: #409eff; }
.stat-v.ok { color: #67c23a; }
.stat-v.warn { color: #e6a23c; }
.sub { color: #909399; font-size: 12px; }
.danger-text { color: #f56c6c; }
.review-bar { display: flex; gap: 8px; margin-bottom: 12px; }
.review-bar .sel { width: 320px; }
.comments { max-height: 520px; overflow-y: auto; padding-right: 8px; }
.c-head { display: flex; align-items: center; gap: 8px; }
.quote-file { color: #409eff; font-size: 12px; font-family: monospace; }
.c-content { margin: 6px 0; white-space: pre-wrap; }
.c-quote pre { background: #f5f7fa; padding: 6px 10px; border-radius: 4px; font-size: 12px; margin: 0; overflow-x: auto; }
.c-reply { background: #ecf5ff; padding: 6px 10px; border-radius: 4px; font-size: 12px; margin-top: 6px; }
.c-mentions { color: #e6a23c; font-size: 12px; margin-top: 4px; }
.detail-box { padding: 0 16px; }
.d-status { display: flex; align-items: center; gap: 10px; margin-bottom: 14px; }
.d-msg { color: #606266; font-size: 13px; }
.d-steps { margin: 10px 0 18px; }
.d-actions { display: flex; gap: 8px; align-items: center; border-top: 1px solid #ebeef5; padding-top: 14px; }
.act-input { width: 200px; }
.lic-row { display: flex; margin-bottom: 10px; font-size: 13px; }
.lic-row > span:first-child { width: 80px; color: #909399; flex-shrink: 0; }
.features { color: #606266; }
</style>
