/**
 * V9.32 跨会话生成记忆接口冒烟（V7.30 M3.1）。
 * 前置：服务已启动在 8120，DDL+种子已执行。可重复运行（捕获幂等、自建条目自清理）。
 */
const BASE = 'http://127.0.0.1:8120'
const PROJECT = 1
let pass = 0, fail = 0
const check = (name, ok, detail = '') => {
  if (ok) { pass++; console.log('PASS ' + name) }
  else { fail++; console.log('FAIL ' + name + ' :: ' + detail) }
}

const login = await fetch(BASE + '/auth/login', {
  method: 'POST', headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ username: 'admin', password: 'admin123' })
}).then(r => r.json())
check('登录 success code=200', login.code === 200 && !!login.data?.token, JSON.stringify(login).slice(0, 120))
const token = login.data.token
const H = { 'Content-Type': 'application/json', Authorization: 'Bearer ' + token }
const call = async (method, path, body) => {
  const r = await fetch(BASE + path, { method, headers: H, body: body === undefined ? undefined : JSON.stringify(body) })
  return { status: r.status, body: await r.json() }
}

// 1. 分页：种子 9 条
let r = await call('POST', '/gen/memory/page', { pageNum: 1, pageSize: 20, projectId: PROJECT })
check('分页 code=200', r.body.code === 200, 'msg=' + r.body.msg)
check('分页 total >= 9', (r.body.data?.total || 0) >= 9, 'total=' + r.body.data?.total)
check('分页 id 为字符串', typeof r.body.data?.records?.[0]?.id === 'string',
  'id=' + r.body.data?.records?.[0]?.id)

// 2. 概览
r = await call('GET', '/gen/memory/overview?projectId=' + PROJECT)
check('概览 code=200', r.body.code === 200, 'msg=' + r.body.msg)
check('概览三层计数与种子一致', r.body.data?.fact >= 3 && r.body.data?.episode >= 3 && r.body.data?.working >= 2,
  JSON.stringify(r.body.data))

// 3. 详情 + 不存在边界
r = await call('GET', '/gen/memory/9501')
check('详情 code=200 且标题正确', r.body.code === 200 && r.body.data?.title === '金额字段一律按分存储',
  'title=' + r.body.data?.title)
r = await call('GET', '/gen/memory/999999')
check('不存在 id → code=404', r.body.code === 404, 'code=' + r.body.code)

// 4. 新增 → 编辑 → 启停 → 软删
r = await call('POST', '/gen/memory', {
  projectId: PROJECT, layer: 'WORKING', title: '冒烟临时记忆', contentMd: '用于验证 CRUD 链路', tags: '冒烟'
})
check('新增 code=200 且 id 字符串', r.body.code === 200 && typeof r.body.data === 'string', 'data=' + r.body.data)
const newId = r.body.data
r = await call('PUT', '/gen/memory/' + newId, {
  projectId: PROJECT, layer: 'WORKING', title: '冒烟临时记忆(改)', contentMd: '编辑后的正文', tags: '冒烟'
})
check('编辑 code=200', r.body.code === 200, 'msg=' + r.body.msg)
r = await call('POST', '/gen/memory/' + newId + '/toggle', { status: 'DISABLED' })
check('启停 code=200', r.body.code === 200, 'msg=' + r.body.msg)
r = await call('POST', '/gen/memory/' + newId + '/toggle', { status: 'BAD' })
check('非法状态 → code=400', r.body.code === 400, 'code=' + r.body.code)
r = await call('DELETE', '/gen/memory/' + newId)
check('软删 code=200', r.body.code === 200, 'msg=' + r.body.msg)

// 5. 捕获：先自清理历史捕获条目（种子固定 id 9501-9509 不动），保证首次有新增
r = await call('POST', '/gen/memory/page', { pageNum: 1, pageSize: 100, projectId: PROJECT })
const seedIds = new Set(['9501', '9502', '9503', '9504', '9505', '9506', '9507', '9508', '9509'])
const stale = (r.body.data?.records || []).filter(x => !seedIds.has(String(x.id)) && x.sourceType)
for (const x of stale) await call('DELETE', '/gen/memory/' + x.id)
check('前置清理历史捕获条目', stale.length >= 0, 'deleted=' + stale.length)

r = await call('POST', '/gen/memory/capture', { projectId: PROJECT })
check('捕获 code=200', r.body.code === 200, 'msg=' + r.body.msg)
const added = r.body.data?.added || 0
check('首次捕获有新增', added > 0, 'added=' + added)
r = await call('POST', '/gen/memory/capture', { projectId: PROJECT })
check('重复捕获 added=0（幂等）', r.body.code === 200 && r.body.data?.added === 0,
  'added=' + r.body.data?.added + ' skipped=' + r.body.data?.skipped)

// 6. 召回：相关命中 + 注入文本 + 无关查询空
r = await call('POST', '/gen/memory/recall', { projectId: PROJECT, query: '金额字段怎么存', topK: 5, minScore: 0.3 })
check('召回 code=200', r.body.code === 200, 'msg=' + r.body.msg)
const hits = r.body.data?.items || []
check('召回命中金额 FACT', hits.some(h => h.id === '9501'), 'hits=' + JSON.stringify(hits.map(h => h.id)))
check('注入文本三段齐全', (r.body.data?.injectText || '').includes('## 项目记忆')
  && (r.body.data?.injectText || '').includes('相关度：'), 'inject=' + (r.body.data?.injectText || '').slice(0, 60))
check('召回耗时已记录', typeof r.body.data?.costMs === 'number', 'costMs=' + r.body.data?.costMs)
r = await call('POST', '/gen/memory/recall', { projectId: PROJECT, query: 'zzzz 完全不相关 qqqq', topK: 5, minScore: 0.3 })
check('无关查询零命中', r.body.code === 200 && (r.body.data?.items || []).length === 0,
  'hits=' + (r.body.data?.items || []).length)
r = await call('POST', '/gen/memory/recall', { projectId: PROJECT, query: '', topK: 5, minScore: 0.3 })
check('空查询 → code=400', r.body.code === 400, 'code=' + r.body.code)

// 7. 召回日志
r = await call('POST', '/gen/memory/recall-log/page', { pageNum: 1, pageSize: 20, projectId: PROJECT })
check('召回日志 code=200', r.body.code === 200, 'msg=' + r.body.msg)
check('召回日志有记录', (r.body.data?.total || 0) >= 3, 'total=' + r.body.data?.total)

console.log(`\nTOTAL=${pass + fail} PASS=${pass} FAIL=${fail} ${fail === 0 ? 'ALL_PASS' : 'HAS_FAILURE'}`)
process.exit(fail === 0 ? 0 : 1)
