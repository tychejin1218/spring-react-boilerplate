import { create } from 'zustand';
import { devtools, persist } from 'zustand/middleware';
import type { User } from '@/features/auth/types/user';

interface UserState {
  user: User | null;
  /** Access 토큰. 메모리에만 두고 저장하지 않는다 (새로고침하면 restoreSession 이 다시 받는다) */
  accessToken: string | null;
  setUser: (user: User) => void;
  setAccessToken: (token: string) => void;
  clearUser: () => void;
}

/**
 * 로그인 사용자 스토어
 *
 * - localStorage 에는 화면 표시용 사용자 정보(user)만 저장한다. 토큰은 저장하지 않는다.
 * - Access 토큰은 메모리에만 있고, Refresh 토큰은 BE 가 내려준 HttpOnly 쿠키에 있어 스크립트가 읽을 수 없다.
 */
export const useUserStore = create<UserState>()(
  devtools(
    persist(
      (set) => ({
        user: null,
        accessToken: null,
        setUser: (user) => set({ user }, false, 'setUser'),
        setAccessToken: (accessToken) => set({ accessToken }, false, 'setAccessToken'),
        clearUser: () => set({ user: null, accessToken: null }, false, 'clearUser'),
      }),
      {
        name: 'user-store',
        // 버전 0 은 토큰까지 저장했다. 버전을 올려 이전에 저장된 토큰을 localStorage 에서 지운다
        version: 1,
        migrate: (persisted) => ({ user: (persisted as Partial<UserState> | null)?.user ?? null }),
        partialize: (state) => ({ user: state.user }),
      },
    ),
    { name: 'UserStore' },
  ),
);
