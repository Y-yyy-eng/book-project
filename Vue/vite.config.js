import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [vue()],
  server: {
    // 前端开发服务器端口（后端 CORS 默认放行 5173）
    port: 5173,
    proxy: {
      // 把 /api 请求转发到网关统一入口，由网关路由到后端服务，避免浏览器跨域
      '/api': {
        target: 'http://localhost:8081',
        changeOrigin: true,
      },
    },
  },
})
