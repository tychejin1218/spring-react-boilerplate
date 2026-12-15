import js from '@eslint/js';
import globals from 'globals';
import reactHooks from 'eslint-plugin-react-hooks';
import reactRefresh from 'eslint-plugin-react-refresh';
import tseslint from 'typescript-eslint';
import { defineConfig, globalIgnores } from 'eslint/config';
import eslintPluginPrettierRecommended from 'eslint-plugin-prettier/recommended';

export default defineConfig([
  globalIgnores(['dist', 'coverage', 'public/mockServiceWorker.js']),
  {
    files: ['**/*.{ts,tsx}'],
    extends: [
      js.configs.recommended,
      tseslint.configs.recommended,
      reactHooks.configs.flat.recommended,
      reactRefresh.configs.vite,
      eslintPluginPrettierRecommended,
    ],
    languageOptions: {
      ecmaVersion: 2020,
      globals: globals.browser,
    },
  },
  {
    // 라우터 설정 파일은 lazy 페이지 컴포넌트를 선언하지만 컴포넌트 모듈이 아니라 라우터 객체를 내보낸다.
    // Fast Refresh 대상이 아니므로 "컴포넌트만 내보내야 한다"는 검사를 끈다
    files: ['src/app/router/router.tsx'],
    rules: {
      'react-refresh/only-export-components': 'off',
    },
  },
]);
