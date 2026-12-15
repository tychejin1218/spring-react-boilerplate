import { env } from '@/app/config/env';
import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import './index.css';
import App from './App.tsx';
import QueryProvider from './app/providers/QueryProvider.tsx';
import { restoreSession } from './app/session/restoreSession';
import ErrorBoundary from './shared/components/common/ErrorBoundary';

const enableMocking = async () => {
  if (env.VITE_ENABLE_MSW) {
    const { worker } = await import('./mocks/browser.ts');
    return worker.start({ onUnhandledRequest: 'bypass' });
  }
};

// 화면을 그리기 전에 세션을 복원해, 새로고침 직후 첫 API 호출부터 Access 토큰이 실리게 한다
enableMocking()
  .then(restoreSession)
  .then(() => {
    createRoot(document.getElementById('root')!).render(
      <StrictMode>
        <ErrorBoundary>
          <QueryProvider>
            <App />
          </QueryProvider>
        </ErrorBoundary>
      </StrictMode>,
    );
  });
