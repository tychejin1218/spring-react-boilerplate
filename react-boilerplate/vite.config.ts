import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';
import path from 'path';

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, path.resolve(import.meta.dirname, 'env'));
  const isPrd = env.VITE_APP_ENV === 'prd';

  return {
    envDir: './env',
    plugins: [react(), tailwindcss()],
    resolve: {
      alias: {
        '@': path.resolve(import.meta.dirname, 'src'),
      },
    },
    build: {
      rolldownOptions: {
        output: {
          // 운영 빌드에서만 console, debugger 를 제거한다
          minify: { compress: { dropConsole: isPrd, dropDebugger: isPrd } },
        },
      },
    },
    test: {
      globals: true,
      environment: 'jsdom',
      setupFiles: './src/test/setup.ts',
      css: true,
      exclude: ['e2e/**', 'node_modules/**'],
      coverage: {
        exclude: ['e2e/**', 'src/mocks/**'],
      },
    },
  };
});
