import { defineConfig } from 'vite';
import vue from '@vitejs/plugin-vue';

export default defineConfig({
    plugins: [vue()],
    server: {
        port: 5174,
        proxy: {
            // 移动端接口统一 /app 前缀，开发期透传到 web-app，浏览器视角同源免 CORS
            '/app': {
                target: 'http://localhost:8081',
                changeOrigin: true
            }
        }
    }
});
