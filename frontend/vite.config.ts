import { defineConfig, loadEnv } from 'vite';

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '');
  // Preserve the browser-facing Host so Spring can recognize same-origin API requests.
  const proxy = {
    '/api': { target: env.API_PROXY_TARGET || 'http://localhost:8080', changeOrigin: false },
  };
  return {
    server: { host: '127.0.0.1', port: 5173, strictPort: true, proxy },
    preview: { proxy },
  };
});
