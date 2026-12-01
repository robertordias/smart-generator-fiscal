import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '');
  const proxy=Object.fromEntries(['/api','/oauth2','/login/oauth2','/logout/connect'].map(path=>[path,{target:env.BACKEND_URL||'http://127.0.0.1:8080',changeOrigin:true}]));
  return {
    plugins: [react()],
    server: { port: 5173, strictPort: true, proxy },
    preview: { port: 4173, strictPort: true, proxy },
    build: { chunkSizeWarningLimit: 700 },
  };
});
