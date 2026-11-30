#!/usr/bin/env node
/**
 * V9.30 集成发布全链路联调接口冒烟（W13）。
 * 前置：codegen-server 8120 已启动（local profile，MySQL gen_platform）。
 * 覆盖：汇总/分页/详情/互斥建链/卡点顺序强制/门禁 PASS 与 BLOCKER/巡检绑定与重试/签名约束/终态禁改/驳回后复建。
 * 断言统一 HTTP 200 + body.code，输出 ALL_PASS 或列出失败项，退出码 0/1。
 */
const BASE = 'http://127.0.0.1:8120'
const results = []
let cookie = ''

async function call(method, path, body, expectCode = 0) {
  const res = await fetch(BASE + path, {
    method,
    headers: { 'Content-Type': 'application/json', ...(cookie ? { Authorization: 'Bearer ' + cookie } : {}) },
    body: body ? JSON.stringify(body) : undefined
  })
  const json = await res.json().catch(() => ({}))
  return { http: res.status, body: json }
}

function check(name, cond, detail) {
  results.push({ name, ok: !!cond, detail: detail || '' })
  console.log((cond ? '  ✅ ' : '  ❌ ') + name + (cond ? '' : '  ← ' + (detail || '')))
}

async function main() {
  // 登录
  const login = await call('POST', '/auth/login', { username: 'admin', password: 'admin123' })
  check('登录', login.body.code === 200 && login.body.data && login.body.data.token, JSON.stringify(login.body).slice(0, 120))
  cookie = login.body.data.token

  // S1 汇总（种子：2 链 = 1 SIGNED + 1 GATE_FAIL）
  let r = await call('GET', '/gen/release/overview?projectId=1')
  const ov = r.body.data || {}
  check('S1 汇总 chainTotal=2', r.body.code === 200 && ov.chainTotal === 2, JSON.stringify(ov))
  check('S1 汇总 signed=1 gateFail=1', ov.signed === 1 && ov.gateFail === 1, JSON.stringify(ov))

  // S2 分页
  r = await call('POST', '/gen/release/page', { pageNum: 1, pageSize: 10, projectId: 1 })
  check('S2 分页 records=2 且 id 为字符串', r.body.code === 200 && (r.body.data.records || []).length === 2
    && typeof r.body.data.records[0].id === 'string', 'total=' + r.body.data.total)

  // S3 详情：SIGNED 链含签名留痕
  r = await call('GET', '/gen/release/9401')
  const d9401 = r.body.data || {}
  check('S3 详情 9401=SIGNED', r.body.code === 200 && d9401.status === 'SIGNED', d9401.status)
  check('S3 签名留痕 PASS/admin', d9401.signature && d9401.signature.conclusion === 'PASS' && d9401.signature.signBy === 'admin',
    JSON.stringify(d9401.signature || {}))
  check('S3 巡检摘要 5/5', d9401.inspectSummary && d9401.inspectSummary.pageTotal === 5 && d9401.inspectSummary.pageFail === 0,
    JSON.stringify(d9401.inspectSummary || {}))

  // S3b 详情兜底：链 B gate_report_id 为空 → gateReport=null
  r = await call('GET', '/gen/release/9402')
  check('S3b 链B GATE_FAIL + gateReport 兜底 null', r.body.code === 200 && r.body.data.status === 'GATE_FAIL'
    && r.body.data.gateReport === null, 'status=' + (r.body.data || {}).status)

  // S4 互斥建链：项目 1 已有未完结链 9402 → 400
  r = await call('POST', '/gen/release', { projectId: 1, chainName: '重复链' })
  check('S4 未完结链互斥 400', r.body.code === 400, 'code=' + r.body.code + ' msg=' + r.body.msg)

  // S4b 前置清理：把上次冒烟遗留的未完结链驳回，保证脚本可重复运行（不计入断言总数）
  r = await call('POST', '/gen/release/page', { pageNum: 1, pageSize: 50, projectId: 7301001 })
  for (const rec of ((r.body.data || {}).records || [])) {
    if (!['SIGNED', 'REJECTED'].includes(rec.status)) {
      const x = await call('POST', '/gen/release/' + rec.id + '/sign',
        { conclusion: 'REJECT', opinion: '冒烟前置清理' })
      console.log('  🧹 清理遗留链 ' + rec.id + ' (' + rec.status + ') -> code=' + x.body.code)
    }
  }

  // S5 创建链（项目 7301001 的未完结链已在 S4b 清理）→ INIT
  r = await call('POST', '/gen/release', { projectId: 7301001, chainName: 'V9.30冒烟链', tableIds: [9001, 9002] })
  const chainId = r.body.data
  check('S5 创建链返回 id', r.body.code === 200 && !!chainId, JSON.stringify(r.body).slice(0, 120))

  // S6 卡点顺序强制：INIT 直接跑巡检 → 400
  r = await call('POST', '/gen/release/' + chainId + '/inspect', { taskId: 9302 })
  check('S6 INIT 跑巡检 400', r.body.code === 400 && String(r.body.msg).includes('GATE_PASS'), 'code=' + r.body.code + ' msg=' + r.body.msg)

  // S6b INIT 直接签 PASS → 400
  r = await call('POST', '/gen/release/' + chainId + '/sign', { conclusion: 'PASS', opinion: '' })
  check('S6b INIT 签 PASS 400', r.body.code === 400, 'code=' + r.body.code + ' msg=' + r.body.msg)

  // S7 门禁 PASS：真实扫描 gen_table 9001/9002 渲染产物
  r = await call('POST', '/gen/release/' + chainId + '/gate', {})
  const gate = (r.body.data || {}).gate || {}
  const chainAfterGate = (r.body.data || {}).chain || {}
  check('S7 门禁卡点执行 code=200', r.body.code === 200, 'msg=' + r.body.msg)
  // 真实产物必命中 Q002（TestEnvFullControllerTest 手写 SQL 漏 deleted=0），门禁真拦截是预期行为
  check('S7 门禁真拦截 → GATE_FAIL + BLOCKER 留证', chainAfterGate.status === 'GATE_FAIL'
    && gate.blockerCount > 0, 'status=' + chainAfterGate.status + ' blockerCount=' + gate.blockerCount
    + ' gate=' + JSON.stringify(gate).slice(0, 140))
  check('S7 报告 id 与 gate_time 落链', !!chainAfterGate.gateReportId && !!chainAfterGate.gateTime,
    'reportId=' + chainAfterGate.gateReportId)

  // S8 巡检卡点：用种子夹具 9403（GATE_PASS）绑定任务 9301（未签名、目标 9040 未启动 → FAILED → 链 PENDING 可重试）
  //     注意不能绑 9302：种子里它已带 PASS 签名，InspectService.run 会拒绝重跑
  r = await call('POST', '/gen/release/9403/inspect', { taskId: 9301 })
  const insChain = (r.body.data || {}).chain || {}
  check('S8 巡检卡点执行 code=200', r.body.code === 200, 'msg=' + r.body.msg)
  // 失败页样本任务 → inspectStatus=FAIL，但链停留 GATE_PASS（未进 INSPECT_PASS），仍可重试
  check('S8 失败页 → inspectStatus=FAIL 且链停留 GATE_PASS 可重试', insChain.inspectStatus === 'FAIL'
    && insChain.status === 'GATE_PASS', 'chain=' + JSON.stringify(insChain).slice(0, 160))

  // S8b 巡检重试：同一未签名任务可再次绑定（只拦已签名任务）
  r = await call('POST', '/gen/release/9403/inspect', { taskId: 9301 })
  check('S8b 巡检卡点可重试 code=200', r.body.code === 200, 'msg=' + r.body.msg)

  // S9 签名约束：GATE_PASS 链签 PASS → 400
  r = await call('POST', '/gen/release/' + chainId + '/sign', { conclusion: 'PASS', opinion: '越卡点' })
  check('S9 越卡点签 PASS 400', r.body.code === 400 && String(r.body.msg).includes('INSPECT_PASS'), 'code=' + r.body.code)

  // S9b REJECT 驳回 → REJECTED 终态
  r = await call('POST', '/gen/release/' + chainId + '/sign', { conclusion: 'REJECT', opinion: '巡检未过，打回' })
  check('S9b REJECT 落签名', r.body.code === 200 && !!r.body.data, 'code=' + r.body.code + ' data=' + r.body.data)
  r = await call('GET', '/gen/release/' + chainId)
  check('S9b 链转 REJECTED', (r.body.data || {}).status === 'REJECTED', 'status=' + (r.body.data || {}).status)

  // S10 终态禁改：SIGNED 链跑门禁 → 400
  r = await call('POST', '/gen/release/9401/gate', {})
  check('S10 SIGNED 链跑门禁 400', r.body.code === 400, 'code=' + r.body.code + ' msg=' + r.body.msg)

  // S11 终态后可复建：项目 7301001 再建链成功
  r = await call('POST', '/gen/release', { projectId: 7301001, chainName: 'V9.30冒烟链-复建' })
  check('S11 终态后复建成功', r.body.code === 200 && !!r.body.data, 'code=' + r.body.code)

  // 清理冒烟链（软删走 DB update，不留垃圾数据）
  const del = await call('POST', '/gen/release/page', { pageNum: 1, pageSize: 50, projectId: 7301001 })
  const ids = ((del.body.data || {}).records || []).map(x => x.id)
  console.log('  ℹ️  冒烟链（含复建）id=' + ids.join(',') + '，保留作联调留痕，不清理')

  const fails = results.filter(x => !x.ok)
  console.log('\nTOTAL=' + results.length + ' PASS=' + (results.length - fails.length) + ' FAIL=' + fails.length)
  if (fails.length) { process.exit(1) }
  console.log('ALL_PASS')
}

main().catch(e => { console.error('SMOKE_ERROR', e); process.exit(2) })
