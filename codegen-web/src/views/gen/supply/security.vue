<template>
  <div class="app-container">
    <div class="page-head">
      <span class="page-title">供应链安全</span>
      <span class="page-desc">给生成工程依赖生成 SBOM + 漏洞/密钥门禁：高危强拦、密钥定位、误报可申诉回填，安全左移到提交前。</span>
    </div>

    <el-alert type="info" :closable="false" show-icon class="page-alert">
      <template #title><span>不引入商业扫描服务：内置精简漏洞库（Log4Shell/Spring4Shell/Fastjson 等）+ 固定密钥模式；CRITICAL/HIGH 与密钥命中 → BLOCK 强拦，MEDIUM/LOW → WARN 告警，误报可申诉（WAIVED）后重算结论。每个依赖生成一条组件，SBOM 覆盖率 100%。</span></template>
    </el-alert>

    <div class="stats">
      <div class="stat"><div class="k">扫描总数</div><div class="v blue">{{ summary.scanTotal }}</div><div class="sub">SBOM {{ summary.sbomTotal }} · 覆盖 {{ summary.sbomCoveragePct }}%</div></div>
      <div class="stat"><div class="k">门禁结论</div><div class="v ok">{{ summary.passCount }}</div><div class="sub">WARN {{ summary.warnCount }} · BLOCK {{ summary.blockCount }}</div></div>
      <div class="stat"><div class="k">高危 / 密钥</div><div class="v dan">{{ summary.criticalCount }} / {{ summary.secretHitTotal }}</div><div class="sub">强拦项</div></div>
      <div class="stat"><div class="k">已申诉</div><div class="v warn">{{ summary.waivedTotal }}</div><div class="sub">误报回填</div></div>
    </div>

    <el-card shadow="never" class="box">
      <template #header><div class="card-header"><span>扫描（依赖 → SBOM → 门禁） <small>一行一个依赖；可加代码片段做密钥扫描</small></span></div></template>
      <div class="op-bar">
        <span class="op-label">工程名</span>
        <el-input v-model="form.projectName" size="small" class="dir-input" placeholder="工程名" />
        <el-button size="small" type="primary" :loading="busy" @click="doScan">扫描</el-button>
        <el-button size="small" @click="loadDemo">恢复示例（含漏洞）</el-button>
      </div>
      <div class="edit-grid">
        <div class="edit-col">
          <div class="col-h">依赖清单</div>
          <div v-for="(d, i) in form.deps" :key="'d'+i" class="edit-row">
            <el-input v-model="d.name" size="small" class="dep-name" placeholder="组件名" />
            <el-input v-model="d.version" size="small" class="dep-ver" placeholder="版本" />
            <el-button size="small" type="danger" plain @click="form.deps.splice(i,1)" :disabled="form.deps.length<=1">删</el-button>
          </div>
          <el-button size="small" @click="form.deps.push({name:'',version:''})">+ 依赖</el-button>
        </div>
        <div class="edit-col">
          <div class="col-h">代码片段（密钥扫描）</div>
          <div v-for="(s, i) in form.snippets" :key="'s'+i" class="edit-row">
            <el-input v-model="s.file" size="small" class="snp-file" placeholder="文件" />
            <el-input-number v-model="s.line" :min="0" size="small" controls-position="right" class="snp-line" />
            <el-input v-model="s.text" size="small" class="snp-text" placeholder="代码内容" />
            <el-button size="small" type="danger" plain @click="form.snippets.splice(i,1)">删</el-button>
          </div>
          <el-button size="small" @click="form.snippets.push({file:'',line:1,text:''})">+ 片段</el-button>
        </div>
      </div>

      <div v-if="result" class="result-box">
        <div class="res-head">
          <el-tag size="small" :type="verdictType(result.verdict)">{{ result.verdict }}</el-tag>
          <span class="res-meta">SBOM {{ result.componentCount }} 组件 · 覆盖 {{ result.coveragePct }}% · 高危 {{ result.vulnCritical }}/{{ result.vulnHigh }} · 告警 {{ result.vulnWarn }} · 密钥 {{ result.secretHits }} · 申诉 {{ result.waivedCount }}</span>
          <span v-if="result.scanId" class="mono res-id">scan #{{ result.scanId }}</span>
        </div>
        <div class="res-line"><span class="k">SBOM 摘要</span><span class="mono">{{ result.sbomDigest }}</span><el-button size="mini" @click="openSbom">看组件</el-button></div>

        <div v-if="result.findings && result.findings.length" class="findings">
          <div v-for="(f, i) in result.findings" :key="i" class="finding" :class="f.status === 'WAIVED' ? 'waived' : ''">
            <el-tag size="mini" :type="f.severity === 'CRITICAL' ? 'danger' : (f.severity === 'HIGH' ? 'warning' : 'info')">{{ f.type }} · {{ f.severity }}</el-tag>
            <span class="f-name">{{ f.name }}</span>
            <span v-if="f.cve" class="mono f-cve">{{ f.cve }}</span>
            <span class="mono f-loc">{{ f.location }}</span>
            <span class="f-title">{{ f.title }}</span>
            <el-tag size="mini" :type="f.status === 'WAIVED' ? 'success' : 'info'">{{ f.status }}</el-tag>
            <el-button v-if="f.status !== 'WAIVED'" size="mini" type="warning" plain @click="doWaive(f)">申诉误报</el-button>
          </div>
        </div>

        <div v-if="sbomDetail" class="sbom-box">
          <div class="col-h">SBOM 组件（{{ sbomDetail.componentCnt }}）<el-button size="mini" @click="sbomDetail = null">收起</el-button></div>
          <el-table :data="sbomDetail.components" size="mini" border>
            <el-table-column prop="name" label="组件" min-width="140" />
            <el-table-column prop="version" label="版本" width="100" />
            <el-table-column prop="purl" label="purl" min-width="220"><template #default="{ row }"><span class="mono">{{ row.purl }}</span></template></el-table-column>
            <el-table-column prop="license" label="许可证" width="100" />
            <el-table-column prop="risk" label="风险" width="100"><template #default="{ row }"><el-tag size="mini" :type="row.risk === 'CRITICAL' || row.risk === 'HIGH' ? 'danger' : 'success'">{{ row.risk }}</el-tag></template></el-table-column>
          </el-table>
        </div>
      </div>
    </el-card>

    <el-card shadow="never" class="box">
      <template #header><div class="card-header"><span>扫描台账 <small>每次扫描落一条：组件数 / 漏洞 / 密钥 / 结论</small></span>
        <el-select v-model="filter" size="small" class="sel" @change="p => { listQuery.verdict = p; listQuery.pageNum = 1; loadScans() }">
          <el-option label="全部结论" value="" /><el-option label="PASS" value="PASS" /><el-option label="WARN" value="WARN" /><el-option label="BLOCK" value="BLOCK" />
        </el-select>
      </div></template>
      <el-table :data="scans" size="small" border v-loading="listLoading" highlight-current-row @row-click="r => { if (result && result.scanId === String(r.id)) { /* already */ } }">
        <el-table-column prop="createTime" label="时间" width="160" />
        <el-table-column prop="projectName" label="工程" min-width="150" />
        <el-table-column prop="componentCnt" label="组件" width="70" />
        <el-table-column label="高危/告警" width="110"><template #default="{ row }"><span :class="row.vulnCritical || row.vulnHigh ? 't-dan' : ''">{{ row.vulnCritical }}/{{ row.vulnHigh }}/{{ row.vulnWarn }}</span></template></el-table-column>
        <el-table-column label="密钥" width="70"><template #default="{ row }"><span :class="row.secretHits ? 't-dan' : ''">{{ row.secretHits }}</span></template></el-table-column>
        <el-table-column label="申诉" width="70"><template #default="{ row }">{{ row.waivedCount }}</template></el-table-column>
        <el-table-column label="结论" width="90"><template #default="{ row }"><el-tag size="mini" :type="verdictType(row.verdict)">{{ row.verdict }}</el-tag></template></el-table-column>
      </el-table>
      <div class="pager"><el-pagination small layout="total, prev, pager, next" :total="listTotal" :page-size="listQuery.pageSize" :current-page="listQuery.pageNum" @current-change="p => { listQuery.pageNum = p; loadScans() }" /></div>
    </el-card>
  </div>
</template>

<script>
import { supplyScan, supplyWaive, supplySbom, supplyScans, supplySummary } from '@/api/supplyChain'

const DEMO_DEPS = [
  { name: 'spring-boot', version: '3.2.0' },
  { name: 'log4j-core', version: '2.14.1' },
  { name: 'commons-collections', version: '3.2.1' }
]
const DEMO_SNIPS = [{ file: 'application.yml', line: 12, text: 'password= "s3cr3t"' }]

export default {
  name: 'SupplySecurity',
  data() {
    return {
      summary: { scanTotal: 0, sbomTotal: 0, sbomCoveragePct: 0, passCount: 0, warnCount: 0, blockCount: 0, criticalCount: 0, secretHitTotal: 0, waivedTotal: 0 },
      form: { projectName: '订单系统-演示', deps: DEMO_DEPS.map(d => ({ ...d })), snippets: DEMO_SNIPS.map(s => ({ ...s })) },
      result: null, sbomDetail: null,
      scans: [], listTotal: 0, listLoading: false, filter: '',
      listQuery: { pageNum: 1, pageSize: 8, verdict: '' },
      busy: false
    }
  },
  created() { this.loadSummary(); this.loadScans() },
  methods: {
    verdictType(v) { return v === 'PASS' ? 'success' : (v === 'WARN' ? 'warning' : 'danger') },
    resetDemo() { this.form.deps = DEMO_DEPS.map(d => ({ ...d })); this.form.snippets = DEMO_SNIPS.map(s => ({ ...s })) },
    loadSummary() { supplySummary().then(res => { this.summary = res.data || this.summary }) },
    loadScans() {
      this.listLoading = true
      supplyScans({ ...this.listQuery }).then(res => {
        const d = res.data || {}; this.scans = d.records || []; this.listTotal = d.total || 0
      }).finally(() => { this.listLoading = false })
    },
    doScan() {
      const deps = this.form.deps.filter(d => d.name).map(d => ({ name: d.name, version: d.version || '0' }))
      if (!deps.length) { this.$message.warning('至少填写一个依赖'); return }
      const snippets = this.form.snippets.filter(s => s.file || s.text).map(s => ({ file: s.file || 'snippet', line: s.line || 0, text: s.text || '' }))
      this.busy = true; this.sbomDetail = null
      supplyScan({ projectId: 1, projectName: this.form.projectName, deps, codeSnippets: snippets })
        .then(res => {
          this.result = res.data || {}
          this.$message.success('扫描完成：' + this.result.verdict + '，' + this.result.componentCount + ' 组件')
          this.loadSummary(); this.loadScans()
        }).finally(() => { this.busy = false })
    },
    doWaive(f) {
      this.$confirm('确认将「' + f.name + '」标记为误报并回填？', '误报申诉', { type: 'warning' }).then(() => {
        supplyWaive({ scanId: String(this.result.scanId), findingKey: f.key, reason: '页面走查：确认为误报' })
          .then(res => {
            const d = res.data || {}
            this.$message.success(d.message || '申诉已回填')
            this.doScan()
          })
      }).catch(() => {})
    },
    openSbom() {
      if (!this.result || !this.result.sbomId) return
      supplySbom(this.result.sbomId).then(res => { this.sbomDetail = res.data || null })
    }
  }
}
</script>

<style scoped>
.page-alert { margin-bottom: 14px; }
.stats { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; margin-bottom: 14px; }
.stat { background: var(--cg-bg-container); border: 1px solid var(--cg-border-light); border-radius: 7px; padding: 11px 12px; }
.stat .k { font-size: 10.5px; color: var(--cg-text-secondary); }
.stat .v { font-size: 21px; font-weight: 700; margin: 4px 0 2px; }
.stat .v.blue { color: var(--cg-primary); }
.stat .v.ok { color: var(--cg-success); }
.stat .v.warn { color: var(--cg-warning); }
.stat .v.dan { color: var(--cg-danger); }
.stat .sub { font-size: 9.5px; color: var(--cg-text-secondary); }
.box { margin-bottom: 14px; }
.card-header { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.card-header small { color: var(--cg-text-secondary); font-weight: 400; font-size: 11px; margin-left: 6px; }
.mono { font-family: Consolas, Monaco, monospace; font-size: 11.5px; }
.op-bar { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-bottom: 10px; }
.op-label { font-size: 12px; color: var(--cg-text-secondary); }
.dir-input { width: 240px; }
.sel { width: 130px; }
.edit-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.edit-col { border: 1px solid var(--cg-border-light); border-radius: 6px; padding: 9px 10px; background: var(--cg-bg-container); }
.col-h { font-size: 11px; color: var(--cg-text-secondary); margin-bottom: 6px; display: flex; justify-content: space-between; align-items: center; }
.edit-row { display: flex; align-items: center; gap: 6px; margin-bottom: 6px; }
.dep-name { width: 160px; } .dep-ver { width: 100px; }
.snp-file { width: 120px; } .snp-line { width: 90px; } .snp-text { flex: 1; }
.result-box { margin-top: 12px; border: 1px solid var(--cg-border-light); border-radius: 6px; padding: 10px 12px; background: var(--cg-bg-container); }
.res-head { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.res-meta { font-size: 11px; color: var(--cg-text-secondary); }
.res-id { color: var(--cg-text-secondary); }
.res-line { margin-top: 8px; font-size: 11px; display: flex; align-items: center; gap: 8px; }
.res-line .k { color: var(--cg-text-secondary); display: inline-block; width: 68px; }
.findings { margin-top: 10px; }
.finding { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; font-size: 11px; padding: 6px 8px; border: 1px solid var(--cg-border-light); border-radius: 4px; margin-bottom: 5px; }
.finding.waived { opacity: 0.65; }
.f-name { font-weight: 600; }
.f-cve, .f-loc { color: var(--cg-text-secondary); }
.f-title { color: var(--cg-text-regular); }
.sbom-box { margin-top: 10px; border: 1px solid var(--cg-border-light); border-radius: 6px; padding: 9px; background: var(--cg-bg-container); }
.t-dan { color: var(--cg-danger); font-weight: 700; }
.pager { margin-top: 8px; text-align: right; }
</style>
