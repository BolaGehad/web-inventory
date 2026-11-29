import { defineConfig, loadEnv } from 'vite';

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), 'VITE_');
  return {
    server: {
      proxy: {
        '/api/v1': { target: env.VITE_INVENTORY_TARGET || 'http://localhost:8080', changeOrigin: true },
        '/api/notifications': { target: env.VITE_NOTIFICATION_TARGET || 'http://localhost:3000', changeOrigin: true },
      },
    },
  };
});
