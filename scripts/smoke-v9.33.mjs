// V9.33 数据批量操作能力包 · 接口冒烟（可重复运行，idempotencyKey 带时间戳）
// 用法：node scripts/smoke-v9.33.mjs
import { execFileSync } from 'node:child_process'
const BASE = 'http://127.0.0.1:8120'
const MYSQL = 'C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe'
function sql(q) {
  return execFileSync(MYSQL, ['-uroot', '-proot', 'gen_platform',
    '--default-character-set=utf8mb4', '-e', q], { encoding: 'utf8' })
}
const TAG = Date.now().toString().slice(-10)
let token = ''
let pass = 0, fail = 0

function check(name, ok, detail = '') {
  if (ok) { pass++; console.log('  PASS ' + name) }
  else { fail++; console.log('  FAIL ' + name + ' :: ' + detail) }
}

async function call(method, path, body, raw = false) {
  const headers = { 'Content-Type': 'application/json' }
  if (token) headers.Authorization = 'Bearer ' + token
  const res = await fetch(BASE + path, {
    method, headers,
    body: body === undefined ? undefined : (raw ? body : JSON.stringify(body))
  })
  const text = await res.text()
  let json = null
  try { json = JSON.parse(text) } catch { json = text }
  return { http: res.status, body: json }
}

async function main() {
  console.log('=== V9.33 批量操作能力包冒烟 tag=' + TAG + ' ===')

  // S1 登录
  let r = await call('POST', '/auth/login', { username: 'admin', password: 'admin123' })
  check('S1 登录 code=200', r.body.code === 200, JSON.stringify(r.body).slice(0, 120))
  token = r.body.data && r.body.data.token
  check('S1 token 非空', !!token)

  // S2 汇总
  r = await call('GET', '/gen/batch/overview')
  check('S2 overview code=200', r.body.code === 200, r.body.msg)
  check('S2 汇总字段齐全', r.body.data && ['total','success','partial','running','failedRows']
    .every(k => typeof r.body.data[k] === 'number'), JSON.stringify(r.body.data))

  // S3 台账分页
  // 前端筛选默认传空串：后端必须按 hasText 忽略，否则 status='' 查成 0 行
  r = await call('POST', '/gen/batch/page', { pageNum: 1, pageSize: 10, batchNo: '', operation: '', status: '' })
  check('S3 台账分页 code=200', r.body.code === 200, r.body.msg)
  check('S3 台账有种子数据', r.body.data && r.body.data.total >= 3 && r.body.data.records.length >= 3,
    'total=' + (r.body.data && r.body.data.total))

  // S4 明细分页
  r = await call('POST', '/gen/batch/items/page', {
    batchNo: 'B202611301505000002C3D4', pageNum: 1, pageSize: 10
  })
  check('S4 明细分页 code=200', r.body.code === 200, r.body.msg)
  check('S4 失败明细含 failReason', r.body.data && r.body.data.records
    .some(i => i.status === 'FAILED' && i.failReason && i.failReason.includes('唯一键')),
    JSON.stringify(r.body.data && r.body.data.records).slice(0, 200))

  // S5 进度
  r = await call('GET', '/gen/batch/progress?batchNo=B202611301505000002C3D4')
  check('S5 进度 code=200', r.body.code === 200, r.body.msg)
  check('S5 进度字段齐全', r.body.data && r.body.data.status === 'PARTIAL'
    && r.body.data.doneShards === r.body.data.totalShards, JSON.stringify(r.body.data))

  // S6 CSV 模板
  r = await call('GET', '/gen/batch/import/template?bizType=gen_table', undefined, true)
  check('S6 CSV 模板含表头', typeof r.body === 'string' && r.body.includes('tableName,tableComment'),
    String(r.body).slice(0, 80))

  // S7 生成侧三态预览
  r = await call('GET', '/gen/batch/generate/preview')
  check('S7 生成预览 code=200', r.body.code === 200, r.body.msg)
  check('S7 OFF 不进默认生成链 + 3 个模板资产', r.body.data && r.body.data.mode === 'INDEPENDENT'
    && r.body.data.paths.length === 3, JSON.stringify(r.body.data))

  // S8 OFF 写盘返回空（零 diff）
  r = await call('POST', '/gen/batch/generate/write', { targetDir: './target' })
  check('S8 OFF 写盘返回空清单', r.body.code === 200 && Array.isArray(r.body.data)
    && r.body.data.length === 0, JSON.stringify(r.body))

  // S9 批量新增：1 成功 + 1 唯一键冲突
  const key = 'smoke-create-' + TAG
  const rows = [
    { rowNo: 1, fields: { tableName: 'smoke_' + TAG, tableComment: '冒烟临时表' } },
    { rowNo: 2, fields: { tableName: 'test_suite', tableComment: '故意重复' } }
  ]
  r = await call('POST', '/gen/batch/create', { bizType: 'gen_table', operation: 'CREATE',
    mode: 'SHARD', idempotencyKey: key, rows })
  check('S9 批量新增 code=200', r.body.code === 200, r.body.msg)
  const batchNo = r.body.data && r.body.data.batchNo
  check('S9 批号格式正确', !!batchNo && /^B\d{18}[0-9A-F]{8}$/.test(batchNo), String(batchNo))

  // S10 进度：部分成功
  r = await call('GET', '/gen/batch/progress?batchNo=' + batchNo)
  check('S10 进度 PARTIAL', r.body.data && r.body.data.status === 'PARTIAL'
    && r.body.data.okRows === 1 && r.body.data.failRows === 1, JSON.stringify(r.body.data))

  // S11 明细：失败行可诊断
  r = await call('POST', '/gen/batch/items/page', { batchNo, pageNum: 1, pageSize: 10 })
  const items = (r.body.data && r.body.data.records) || []
  check('S11 逐条明细 2 行且失败原因可读', items.length === 2
    && items.some(i => i.status === 'FAILED' && i.failReason.includes('test_suite')),
    JSON.stringify(items).slice(0, 240))

  // S12 幂等回放：同键同内容
  r = await call('POST', '/gen/batch/create', { bizType: 'gen_table', operation: 'CREATE',
    mode: 'SHARD', idempotencyKey: key, rows })
  check('S12 同键同内容回放首次 batchNo', r.body.code === 200 && r.body.data.replay === true
    && r.body.data.batchNo === batchNo, JSON.stringify(r.body))

  // S13 同键不同内容 409
  r = await call('POST', '/gen/batch/create', { bizType: 'gen_table', operation: 'CREATE',
    mode: 'SHARD', idempotencyKey: key,
    rows: [{ rowNo: 1, fields: { tableName: 'changed_' + TAG } }] })
  check('S13 同键不同指纹返回 409', r.body.code === 409, JSON.stringify(r.body))

  // S14 批量修改：只改注释，验证 FieldStrategy.IGNORED 的 projectId 未被清空
  const rowBefore = sql('SELECT project_id, table_comment FROM gen_table WHERE id=9001').trim().split('\n')[1] || ''
  const pidBefore = rowBefore.split('\t')[0]
  r = await call('POST', '/gen/batch/update', { bizType: 'gen_table', operation: 'UPDATE',
    mode: 'SHARD', idempotencyKey: 'smoke-update-' + TAG,
    rows: [{ rowNo: 1, id: '9001', fields: { tableComment: '冒烟临时注释-' + TAG } }] })
  check('S14 批量修改 code=200', r.body.code === 200, r.body.msg)
  const rowAfter = sql('SELECT project_id, table_comment FROM gen_table WHERE id=9001').trim().split('\n')[1] || ''
  const pidAfter = rowAfter.split('\t')[0]
  check('S14 projectId 未被 IGNORED 清空', pidAfter === pidBefore && !!pidAfter,
    'before=' + pidBefore + ' after=' + pidAfter)

  // S15 批量删除（逻辑删）
  r = await call('POST', '/gen/batch/delete', { bizType: 'gen_table',
    idempotencyKey: 'smoke-delete-' + TAG, ids: ['9002'] })
  check('S15 批量删除 code=200', r.body.code === 200, r.body.msg)
  check('S15 逻辑删 deleted=1', sql('SELECT deleted FROM gen_table WHERE id=9002').includes('1'))
  // 还原测试改动，保持库可被下一轮冒烟复用
  sql("UPDATE gen_table SET deleted=0 WHERE id=9002; UPDATE gen_table SET table_comment='测试套件' WHERE id=9001;")

  // S16 CSV 预览：错误行标红
  const csv = 'tableName,tableComment,className\nsmoke_' + TAG + '_a,A类, SmokeA\n,缺表名,SmokeB\n'
  r = await call('POST', '/gen/batch/import/preview', { fileName: 'smoke.csv', content: csv, bizType: 'gen_table' })
  check('S16 CSV 预览 code=200', r.body.code === 200, r.body.msg)
  check('S16 错误行被识别', r.body.data && r.body.data.errorRows >= 1
    && r.body.data.validRows >= 1, JSON.stringify(r.body.data && {
      valid: r.body.data.validRows, error: r.body.data.errorRows }))

  // S17 导入提交
  r = await call('POST', '/gen/batch/import/commit', { batchNo: 'B' + TAG + '-IMPORT',
    bizType: 'gen_table', mode: 'SHARD', headerMap: { tableName: 'tableName', tableComment: 'tableComment' },
    rows: [{ tableName: 'imp_' + TAG + '_1', tableComment: '导入A' },
           { tableName: 'imp_' + TAG + '_2', tableComment: '导入B' }] })
  check('S17 导入提交 code=200', r.body.code === 200, r.body.msg)

  // S18 详情
  r = await call('GET', '/gen/batch/detail?batchNo=' + batchNo)
  check('S18 批次详情 code=200', r.body.code === 200 && r.body.data && r.body.data.batchNo === batchNo,
    JSON.stringify(r.body).slice(0, 120))

  // S19 限流（放最后：admin 本轮已提交多次，连续打满 10 次必出 429）
  let limited = false
  for (let i = 0; i < 12; i++) {
    r = await call('POST', '/gen/batch/create', { bizType: 'gen_table', mode: 'SHARD',
      idempotencyKey: 'smoke-limit-' + TAG + '-' + i,
      rows: [{ rowNo: 1, fields: { tableName: 'limit_' + TAG + '_' + i } }] })
    if (r.body.code === 429) { limited = true; break }
  }
  check('S19 超限返回 429', limited, '未在 12 次内触发限流')
  check('S19 限流不进线程池（无 5xx）', r.http === 200, 'http=' + r.http)

  console.log(`\n=== 合计 ${pass + fail} 项：${pass} PASS / ${fail} FAIL ===`)
  process.exit(fail === 0 ? 0 : 1)
}

main().catch(e => { console.error(e); process.exit(1) })
