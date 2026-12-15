package com.example.api.auth.controller;

import com.example.api.auth.component.RefreshTokenCookie;
import com.example.api.auth.dto.AuthDto;
import com.example.api.auth.service.AuthService;
import com.example.api.common.response.BaseResponse;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 인증 컨트롤러
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController implements AuthControllerDocs {

  private static final String BEARER_PREFIX = "Bearer ";

  private final AuthService authService;
  private final RefreshTokenCookie refreshTokenCookie;

  @Override
  @PostMapping("/register")
  public BaseResponse<Void> register(
      @RequestBody @Valid AuthDto.RegisterRequest request) {
    authService.register(request);
    return BaseResponse.ok();
  }

  @Override
  @GetMapping("/verify-email")
  public BaseResponse<AuthDto.TokenResponse> verifyEmail(
      @RequestParam String token, HttpServletResponse response) {
    return BaseResponse.ok(withRefreshCookie(authService.verifyEmail(token), response));
  }

  @Override
  @PostMapping("/resend-verification")
  public BaseResponse<Void> resendVerification(
      @RequestBody @Valid AuthDto.ResendVerificationRequest request) {
    authService.resendVerification(request);
    return BaseResponse.ok();
  }

  @Override
  @PostMapping("/login")
  public BaseResponse<AuthDto.TokenResponse> login(
      @RequestBody @Valid AuthDto.LoginRequest request, HttpServletResponse response) {
    return BaseResponse.ok(withRefreshCookie(authService.login(request), response));
  }

  @Override
  @PostMapping("/logout")
  public BaseResponse<Void> logout(
      @CookieValue(name = RefreshTokenCookie.NAME, required = false) String refreshToken,
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
      HttpServletResponse response) {
    String accessToken = StringUtils.startsWith(authorization, BEARER_PREFIX)
        ? authorization.substring(BEARER_PREFIX.length())
        : null;
    authService.logout(
        AuthDto.RefreshRequest.builder().refreshToken(refreshToken).build(), accessToken);
    refreshTokenCookie.clear(response);
    return BaseResponse.ok();
  }

  @Override
  @PostMapping("/token/refresh")
  public BaseResponse<AuthDto.TokenResponse> refresh(
      @CookieValue(name = RefreshTokenCookie.NAME, required = false) String refreshToken,
      HttpServletResponse response) {
    AuthDto.TokenResponse tokens = authService.refresh(
        AuthDto.RefreshRequest.builder().refreshToken(refreshToken).build());
    return BaseResponse.ok(withRefreshCookie(tokens, response));
  }

  @Override
  @PostMapping("/password/reset-request")
  public BaseResponse<Void> requestPasswordReset(
      @RequestBody @Valid AuthDto.PasswordResetRequest request) {
    authService.requestPasswordReset(request);
    return BaseResponse.ok();
  }

  @Override
  @PostMapping("/password/reset")
  public BaseResponse<Void> resetPassword(
      @RequestBody @Valid AuthDto.PasswordReset request) {
    authService.resetPassword(request);
    return BaseResponse.ok();
  }

  /**
   * 리프레시 토큰을 쿠키로 실어 보낸다. 응답 본문에는 Access 토큰만 남는다
   *
   * @param tokens   발급한 토큰
   * @param response HTTP 응답
   * @return 같은 토큰 응답
   */
  private AuthDto.TokenResponse withRefreshCookie(
      AuthDto.TokenResponse tokens, HttpServletResponse response) {
    refreshTokenCookie.write(response, tokens.getRefreshToken());
    return tokens;
  }
}
