import { useUserStore } from '@/app/stores/useUserStore';
import type { MemberRole } from '@/features/auth/types/user';
import { refreshAccessToken } from '@/shared/apis/instance';
import { parseEmailFromToken, parseRoleFromToken } from '@/shared/utils/token';

/**
 * 새로고침 후 세션 복원
 *
 * Access 토큰은 메모리에만 있어 새로고침하면 사라진다. 저장된 사용자 정보가 있으면(= 로그인했던 브라우저)
 * 화면을 그리기 전에 Refresh 토큰 쿠키로 Access 토큰을 다시 받는다.
 * 사용자 정보도 새 토큰에서 다시 읽어, localStorage 값을 고쳐도 화면 권한이 바뀌지 않게 한다.
 * 재발급에 실패하면(만료, 로그아웃, 네트워크 오류) 로그아웃 상태로 시작한다.
 */
export const restoreSession = async (): Promise<void> => {
  if (!useUserStore.getState().user) return;

  try {
    const accessToken = await refreshAccessToken();
    const email = parseEmailFromToken(accessToken);
    useUserStore.getState().setUser({ userId: email, name: email, email, role: parseRoleFromToken(accessToken) as MemberRole });
  } catch {
    useUserStore.getState().clearUser();
  }
};
