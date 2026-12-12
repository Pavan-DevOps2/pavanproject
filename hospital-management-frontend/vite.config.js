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
  optimizeDeps: {
    include: ['react', 'react-dom', 'axios', 'lucide-react', 'jspdf', 'jspdf-autotable']
  },
  build: {
    rollupOptions: {
      output: {
        manualChunks: {
          'vendor-react': ['react', 'react-dom'],
          'vendor-icons': ['lucide-react'],
          'vendor-pdf': ['jspdf', 'jspdf-autotable'],
          'vendor-http': ['axios']
        }
      }
    }
  },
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
