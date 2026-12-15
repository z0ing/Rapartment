import { defineConfig } from 'vite';
import vue from '@vitejs/plugin-vue';

// 开发期代理到后端：本机 web-admin 8080 / ai 8081。
// 默认指 VM（12-14 实测的部署机）；要在本机起后端时用 VITE_PROXY_ADMIN / VITE_PROXY_AI 覆盖。
const ADMIN_TARGET = process.env.VITE_PROXY_ADMIN || 'http://192.168.12.129:8080';
const AI_TARGET = process.env.VITE_PROXY_AI || 'http://192.168.12.129:8081';

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/admin': { target: ADMIN_TARGET, changeOrigin: true },
      '/ai': {
        target: AI_TARGET,
        changeOrigin: true,
        // SSE 不能缓冲：否则 stage / delta 事件会攒到结束才一次性吐给浏览器
        configure: proxy => proxy.on('proxyRes', res => {
          if ((res.headers['content-type'] || '').includes('text/event-stream')) {
            res.headers['cache-control'] = 'no-cache';
          }
        })
      }
    }
  }
});
