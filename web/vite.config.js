import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 前端 dev server：5173；/api 开头的请求代理到 SpringBoot 业务后端（127.0.0.1:8080）
// 后端接口本身带 /api 前缀，所以不做路径重写；测试时可用环境变量 VITE_API_TARGET 临时指向别的端口
const target = process.env.VITE_API_TARGET || 'http://127.0.0.1:8080'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target,
        changeOrigin: true,
      },
    },
  },
})
