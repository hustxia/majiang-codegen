#!/usr/bin/env node
/**
 * inspect-page.mjs —— V9.29 验收巡检：CDP 打开单页 → 抓四类错误 → 空表格检测 → 截图
 *
 * 复用 fullstack-dev/scripts/ui-check.mjs 的 CDP 直连模式（Node 18+ 自带 fetch/WebSocket，
 * 本机 Chrome/Edge，无需 npm 安装），在此基础上新增：
 *   - 空表格检测：表格 0 行 且 分页显示"共 N 条"(N>0) → emptyTable=true
 *     （坑库 spring-boot-3.md：Vue 渲染异常只进 errorCaptured，console 无错，故需独立判据）
 *   - 四类错误数组全量输出（ok 仅覆盖 console/page/failed，httpErrors 由后端单独统计）
 *
 * 用法：
 *   node inspect-page.mjs --app http://127.0.0.1:9040 --path /demo/order \
 *        --out <abs.png> [--token T --cookie Codegen-Token] [--wait 3500]
 *
 * stdout：单个 JSON（url/title/screenshot/consoleErrors/pageErrors/failedRequests/httpErrors/
 *         emptyTable/tableRows/paginationTotal/ok）
 * 退出码：0=ok(true)  1=有问题(明细 JSON)  2=环境错误(浏览器/参数/超时)
 */
import { spawn } from 'node:child_process'
import { existsSync, mkdirSync, writeFileSync, rmSync } from 'node:fs'
import { dirname, resolve } from 'node:path'
import { tmpdir } from 'node:os'

const argv = process.argv.slice(2)
const arg = (name, def = null) => {
  const i = argv.indexOf(`--${name}`)
  return i >= 0 && argv[i + 1] && !argv[i + 1].startsWith('--') ? argv[i + 1] : def
}

const opts = {
  app: arg('app', ''),
  path: arg('path', '/'),
  token: arg('token', ''),
  cookie: arg('cookie', ''),
  out: arg('out', 'inspect.png'),
  wait: Number(arg('wait', '3500')),
  width: Number(arg('width', '1440')),
  height: Number(arg('height', '900')),
  port: Number(arg('port', '0'))
}

if (!opts.app) {
  console.error('缺少 --app')
  process.exit(2)
}

const BROWSERS = [
  'C:/Program Files/Google/Chrome/Application/chrome.exe',
  'C:/Program Files (x86)/Google/Chrome/Application/chrome.exe',
  'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe',
  'C:/Program Files/Microsoft/Edge/Application/msedge.exe'
]
const browser = BROWSERS.find((p) => existsSync(p))
if (!browser) {
  console.error('未找到 Chrome / Edge')
  process.exit(2)
}

const sleep = (ms) => new Promise((r) => setTimeout(r, ms))
async function freePort() {
  const net = await import('node:net')
  return new Promise((res) => {
    const srv = net.createServer()
    srv.listen(0, '127.0.0.1', () => {
      const p = srv.address().port
      srv.close(() => res(p))
    })
  })
}

const profileDir = resolve(tmpdir(), `inspect-page-${Date.now()}`)
let child = null
function shutdown(code) {
  try { if (child) child.kill() } catch { /* ignore */ }
  try { rmSync(profileDir, { recursive: true, force: true }) } catch { /* ignore */ }
  process.exit(code)
}

;(async () => {
  const debugPort = opts.port || (await freePort())
  child = spawn(browser, [
    '--headless=new',
    `--remote-debugging-port=${debugPort}`,
    `--user-data-dir=${profileDir}`,
    `--window-size=${opts.width},${opts.height}`,
    '--no-first-run', '--no-default-browser-check',
    '--disable-gpu', '--hide-scrollbars', '--disable-extensions',
    'about:blank'
  ], { stdio: 'ignore' })

  let ready = false
  for (let i = 0; i < 50; i++) {
    try {
      const r = await fetch(`http://127.0.0.1:${debugPort}/json/version`)
      if (r.ok) { ready = true; break }
    } catch { /* not up yet */ }
    await sleep(200)
  }
  if (!ready) {
    console.error(`浏览器调试端口 ${debugPort} 未就绪`)
    shutdown(2)
  }

  const target = await (await fetch(
    `http://127.0.0.1:${debugPort}/json/new?${encodeURIComponent('about:blank')}`,
    { method: 'PUT' }
  )).json()

  const ws = new WebSocket(target.webSocketDebuggerUrl)
  await new Promise((res, rej) => {
    ws.onopen = res
    ws.onerror = () => rej(new Error('无法连接调试 WebSocket'))
  })

  let seq = 0
  const pending = new Map()
  const consoleErrors = []
  const pageErrors = []
  const failedRequests = []
  const httpErrors = []

  ws.onmessage = (e) => {
    const msg = JSON.parse(e.data)
    if (msg.id && pending.has(msg.id)) {
      pending.get(msg.id)(msg)
      pending.delete(msg.id)
      return
    }
    const p = msg.params || {}
    switch (msg.method) {
      case 'Runtime.consoleAPICalled':
        if (p.type === 'error') {
          consoleErrors.push((p.args || []).map((a) => a.value ?? a.description ?? a.type).join(' ').slice(0, 500))
        }
        break
      case 'Runtime.exceptionThrown':
        pageErrors.push(
          (p.exceptionDetails?.exception?.description || p.exceptionDetails?.text || 'unknown').slice(0, 500)
        )
        break
      case 'Network.loadingFailed':
        if (!p.canceled) failedRequests.push(`${p.type || ''} ${p.errorText || ''}`.trim())
        break
      case 'Network.responseReceived':
        if (p.response && p.response.status >= 400) {
          httpErrors.push(`${p.response.status} ${p.response.url}`.slice(0, 300))
        }
        break
    }
  }

  const send = (method, params = {}) =>
    new Promise((res, rej) => {
      const id = ++seq
      pending.set(id, (m) => (m.error ? rej(new Error(`${method}: ${m.error.message}`)) : res(m.result)))
      ws.send(JSON.stringify({ id, method, params }))
    })

  await send('Runtime.enable')
  await send('Network.enable')
  await send('Page.enable')
  await send('Emulation.setDeviceMetricsOverride', {
    width: opts.width, height: opts.height, deviceScaleFactor: 1, mobile: false
  })

  if (opts.token && opts.cookie) {
    const [rawName, rawVal] = opts.cookie.split('=')
    const name = rawName.trim()
    const value = (rawVal ?? opts.token).trim()
    let host = 'localhost'
    try { host = new URL(opts.app).hostname } catch { /* keep default */ }
    if (name.startsWith('ls:')) {
      // 生成物 Vue3 前端从 localStorage 读 token（axios 拦截器转 Bearer 头），
      // cookie 注入无效。先导航到目标源，写入 localStorage 后二次导航生效。
      await send('Page.navigate', { url: opts.app.replace(/\/+$/, '') + '/' })
      await sleep(1200)
      const key = name.slice(3).trim()
      await send('Runtime.evaluate', {
        expression: `localStorage.setItem(${JSON.stringify(key)}, ${JSON.stringify(value)})`
      })
    } else {
      await send('Network.setCookie', { name, value, domain: host, path: '/', httpOnly: false, secure: false })
    }
  }

  // path 自动补前导 /（坑库 MSYS_NO_PATHCONV：Windows 传参时 --path 值不被 Git Bash 改写）
  const tail = opts.path.startsWith('/') ? opts.path : `/${opts.path}`
  const url = opts.app.replace(/\/+$/, '') + tail
  await send('Page.navigate', { url })
  await sleep(opts.wait)

  // 空表格检测：表格 0 行 且 分页"共 N 条"(N>0)
  // 平台 Vue2.7/ElementUI 用 .el-table__body tbody tr / .el-pagination__total；
  // 生成物 Vite/Vue3 也可能用原生 table —— 两套选择器都覆盖。
  const probe = await send('Runtime.evaluate', {
    expression: `(() => {
      const rows = document.querySelectorAll('.el-table__body tbody tr, .el-table__row, table tbody tr').length;
      const pt = document.querySelector('.el-pagination__total, .ant-pagination-total-text, [class*=pagination] [class*=total]');
      const m = pt && pt.textContent && pt.textContent.match(/\\d+/);
      const total = m ? Number(m[0]) : -1;
      return { rows, total };
    })()`,
    returnByValue: true
  }).then((r) => r.result?.value || { rows: -1, total: -1 }).catch(() => ({ rows: -1, total: -1 }))

  const tableRows = Number(probe.rows ?? -1)
  const paginationTotal = Number(probe.total ?? -1)
  const emptyTable = tableRows === 0 && paginationTotal > 0

  const shot = await send('Page.captureScreenshot', { format: 'png', captureBeyondViewport: true })
  const outPath = resolve(opts.out)
  mkdirSync(dirname(outPath), { recursive: true })
  writeFileSync(outPath, Buffer.from(shot.data, 'base64'))

  const title = await send('Runtime.evaluate', { expression: 'document.title', returnByValue: true })
    .then((r) => r.result?.value ?? '').catch(() => '')

  const result = {
    url,
    title,
    screenshot: outPath,
    consoleErrors,
    pageErrors,
    failedRequests,
    httpErrors,
    emptyTable,
    tableRows,
    paginationTotal,
    ok: consoleErrors.length === 0 && pageErrors.length === 0 && failedRequests.length === 0
  }
  console.log(JSON.stringify(result, null, 2))
  shutdown(result.ok && !emptyTable ? 0 : 1)
})().catch((e) => {
  console.error('inspect-page 失败：', e.message)
  shutdown(2)
})
