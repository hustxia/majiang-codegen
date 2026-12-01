#!/usr/bin/env node
/**
 * demo-server.mjs —— V9.35 演示静态服务：dist 静态 + history 回退 + /prod-api 代理 8120
 * 用法: node demo-server.mjs [port=8090]
 */
import http from 'node:http'
import { readFile, stat } from 'node:fs/promises'
import { existsSync } from 'node:fs'
import { join, extname, resolve } from 'node:path'

const PORT = Number(process.argv[2] || 8090)
const ROOT = resolve(process.argv[3] || 'dist')
const API_BASE = '/prod-api'
const API_TARGET = { host: '127.0.0.1', port: 8120 }

const MIME = {
  '.html': 'text/html; charset=utf-8', '.js': 'application/javascript', '.css': 'text/css',
  '.png': 'image/png', '.jpg': 'image/jpeg', '.gif': 'image/gif', '.svg': 'image/svg+xml',
  '.ico': 'image/x-icon', '.woff': 'font/woff', '.woff2': 'font/woff2', '.ttf': 'font/ttf',
  '.json': 'application/json', '.map': 'application/json', '.webp': 'image/webp', '.mp4': 'video/mp4'
}

function proxy(req, res) {
  const opts = {
    host: API_TARGET.host, port: API_TARGET.port,
    path: req.url.replace(API_BASE, ''),
    method: req.method,
    headers: { ...req.headers, host: `${API_TARGET.host}:${API_TARGET.port}` }
  }
  const upstream = http.request(opts, ur => {
    res.writeHead(ur.statusCode, ur.headers)
    ur.pipe(res)
  })
  upstream.on('error', () => {
    res.writeHead(502, { 'Content-Type': 'application/json' })
    res.end(JSON.stringify({ code: 502, msg: '后端服务不可用（8120）' }))
  })
  req.pipe(upstream)
}

const server = http.createServer(async (req, res) => {
  if (req.url.startsWith(API_BASE + '/') || req.url === API_BASE) {
    return proxy(req, res)
  }
  let path = decodeURIComponent(req.url.split('?')[0])
  let file = join(ROOT, path)
  try {
    const st = await stat(file)
    if (st.isDirectory()) file = join(file, 'index.html')
  } catch {
    if (!existsSync(file) && !extname(path)) file = join(ROOT, 'index.html') // history 回退
  }
  try {
    const buf = await readFile(file)
    res.writeHead(200, { 'Content-Type': MIME[extname(file)] || 'application/octet-stream' })
    res.end(buf)
  } catch {
    res.writeHead(404); res.end('Not Found')
  }
})

server.listen(PORT, () => console.log(`demo server: http://localhost:${PORT}  root=${ROOT}  api=/prod-api -> 8120`))
