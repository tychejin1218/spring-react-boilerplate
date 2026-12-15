import { http, HttpResponse } from 'msw';
import { env } from '@/app/config/env';
import { restoreSession } from '@/app/session/restoreSession';
import { useUserStore } from '@/app/stores/useUserStore';
import { server } from '@/mocks/server';

const BASE = env.VITE_API_BASE_URL;

/** 서명 검증 없이 payload 만 읽으므로 형식만 맞춘 토큰 */
const fakeToken = (email: string, role: string) => `h.${btoa(JSON.stringify({ sub: email, role }))}.s`;

describe('restoreSession', () => {
  let refreshCalls = 0;

  beforeEach(() => {
    refreshCalls = 0;
    useUserStore.getState().clearUser();
  });

  it('저장된 사용자가 없으면 갱신을 호출하지 않는다', async () => {
    server.use(
      http.post(`${BASE}/auth/token/refresh`, () => {
        refreshCalls += 1;
        return HttpResponse.json({ statusCode: 'OK', message: '성공', data: { accessToken: fakeToken('a@a.com', 'ROLE_USER') } });
      }),
    );

    await restoreSession();

    expect(refreshCalls).toBe(0);
    expect(useUserStore.getState().accessToken).toBeNull();
  });

  it('저장된 사용자가 있으면 Access 토큰을 다시 받고, 사용자 정보는 새 토큰 기준으로 맞춘다', async () => {
    // localStorage 의 role 을 ROLE_ADMIN 으로 고쳐 둔 경우를 가정
    useUserStore.setState({ user: { userId: 'a@a.com', name: 'a@a.com', email: 'a@a.com', role: 'ROLE_ADMIN' }, accessToken: null });
    const token = fakeToken('a@a.com', 'ROLE_USER');
    server.use(http.post(`${BASE}/auth/token/refresh`, () => HttpResponse.json({ statusCode: 'OK', message: '성공', data: { accessToken: token } })));

    await restoreSession();

    expect(useUserStore.getState().accessToken).toBe(token);
    expect(useUserStore.getState().user).toMatchObject({ email: 'a@a.com', role: 'ROLE_USER' });
  });

  it('갱신에 실패하면 로그아웃 상태로 시작한다', async () => {
    useUserStore.setState({ user: { userId: 'a@a.com', name: 'a@a.com', email: 'a@a.com', role: 'ROLE_USER' }, accessToken: null });
    server.use(http.post(`${BASE}/auth/token/refresh`, () => HttpResponse.json({ statusCode: 'AUTH_REFRESH_TOKEN_INVALID', message: '' }, { status: 401 })));

    await restoreSession();

    expect(useUserStore.getState()).toMatchObject({ user: null, accessToken: null });
  });
});
