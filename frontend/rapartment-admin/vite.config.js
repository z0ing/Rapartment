import { defineConfig } from 'vite';
import vue from '@vitejs/plugin-vue';

export default defineConfig({
    plugins: [vue()],
    server: {
        port: 5173,
        proxy: {
            // 开发期把 /admin 透传到后端，浏览器视角保持同源，不碰 CORS
            '/admin': {
                target: 'http://localhost:8080',
                changeOrigin: true
            }
        }
    }
});
