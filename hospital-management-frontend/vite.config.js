import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

const backendTarget = process.env.VITE_BACKEND_URL || 'http://localhost:8080';

const apiProxy = {
  target: backendTarget,
  changeOrigin: true,
  configure: proxy => {
    proxy.on('proxyReq', proxyReq => {
      // Requests arrive same-origin at Vite; drop forwarded browser Origin so backend doesn't reject tunnel hostnames as cross-origin
      proxyReq.removeHeader('origin');
    });
  }
};

export default defineConfig({
  plugins: [react()],
  server: {
    host: true,
    port: 5173,
    allowedHosts: true,
    proxy: {
      '/api': apiProxy
    }
  },
  preview: {
    host: true,
    port: 5173,
    allowedHosts: true,
    proxy: {
      '/api': apiProxy
    }
  }
});
