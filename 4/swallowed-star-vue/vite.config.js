import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'

// 后端地址：优先读环境变量 VITE_API_TARGET，未设置时默认本机 8081。
// 若前端与后端不在同一台机器，可在项目根目录新建 .env.local 写：
//   VITE_API_TARGET=http://192.168.x.x:8081
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const apiTarget = (env.VITE_API_TARGET || 'http://localhost:8081').replace(/\/$/, '')
  return {
    plugins: [vue()],
    server: {
      host: true,
      port: 5173,
      open: true,
      proxy: {
        // 开发环境把 /api 请求转发到 Spring Boot 后端
        '/api': {
          target: apiTarget,
          changeOrigin: true
        }
      }
    }
  }
})
