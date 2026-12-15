import api from '@/shared/apis/instance';
import type { ApiResponse } from '@/shared/types/api';

/** Refresh 토큰은 본문에 없다. BE 가 HttpOnly 쿠키로 내려준다 */
export interface TokenResponse {
  accessToken: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  email: string;
  name: string;
  password: string;
}

export const postLogin = (data: LoginRequest): Promise<ApiResponse<TokenResponse>> =>
  api.post<ApiResponse<TokenResponse>>('/auth/login', data).then((res) => res.data);

export const postRegister = (data: RegisterRequest): Promise<ApiResponse<null>> => api.post<ApiResponse<null>>('/auth/register', data).then((res) => res.data);

export const getVerifyEmail = (token: string): Promise<ApiResponse<TokenResponse>> =>
  api.get<ApiResponse<TokenResponse>>(`/auth/verify-email?token=${token}`).then((res) => res.data);

export const postResendVerification = (email: string): Promise<ApiResponse<null>> =>
  api.post<ApiResponse<null>>('/auth/resend-verification', { email }).then((res) => res.data);

/** Refresh 토큰 쿠키가 요청에 실려 가고, BE 가 그 쿠키를 지운다 */
export const postLogout = (): Promise<ApiResponse<null>> => api.post<ApiResponse<null>>('/auth/logout').then((res) => res.data);

export interface PasswordResetRequest {
  token: string;
  newPassword: string;
}

export const postPasswordResetRequest = (email: string): Promise<ApiResponse<null>> =>
  api.post<ApiResponse<null>>('/auth/password/reset-request', { email }).then((res) => res.data);

export const postPasswordReset = (data: PasswordResetRequest): Promise<ApiResponse<null>> =>
  api.post<ApiResponse<null>>('/auth/password/reset', data).then((res) => res.data);
