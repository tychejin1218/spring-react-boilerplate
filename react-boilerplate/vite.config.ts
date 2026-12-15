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
        // 테스트가 불러오지 않은 파일도 집계해, 테스트가 없는 코드가 수치에서 빠지지 않게 한다
        include: ['src/**/*.{ts,tsx}'],
        exclude: ['e2e/**', 'src/mocks/**', 'src/**/mocks/**', 'src/test/**', 'src/main.tsx', 'src/**/*.d.ts'],
        // 기준에 못 미치면 `npm run test:coverage` 가 실패한다 (CI 포함). 테스트를 늘리면 함께 올린다
        thresholds: {
          statements: 45,
          branches: 45,
          functions: 40,
          lines: 45,
        },
      },
    },
  };
});
