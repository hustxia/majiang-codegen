import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueJsx from '@vitejs/plugin-vue-jsx'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), 'VUE_APP_')

  return {
    plugins: [vue(), vueJsx()],
    resolve: {
      alias: {
        '@': path.resolve(fileURLToPath(new URL('.', import.meta.url)), 'src')
      },
      extensions: ['.vue', '.mjs', '.js', '.mts', '.ts', '.jsx', '.tsx', '.json'],
      mainFiles: ['index']
    },
    server: {
      port: 9530,
      open: true,
      proxy: {
        [env.VUE_APP_BASE_API || '/dev-api']: {
          target: env.VUE_APP_PROXY_TARGET || 'http://127.0.0.1:8120',
          changeOrigin: true,
          rewrite: p => p.replace(new RegExp('^' + (env.VUE_APP_BASE_API || '/dev-api')), '')
        }
      }
    },
    build: {
      outDir: 'dist',
      sourcemap: false,
      chunkSizeWarningLimit: 2000
    },
    define: {
      // 只替换具体键，不能整体替换 process.env：Vite 会对非字符串值再 JSON.stringify，
      // 导致 VUE_APP_BASE_API 变成带引号的字符串（baseURL 畸形、所有请求 404）
      'process.env.VUE_APP_BASE_API': JSON.stringify(env.VUE_APP_BASE_API || ''),
      'process.env.NODE_ENV': JSON.stringify(mode)
    }
  }
})
