package com.example.api.auth.component;

import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * 리프레시 토큰 쿠키
 *
 * <p>리프레시 토큰은 응답 본문이 아니라 쿠키로만 내려준다.
 * <ul>
 *   <li>HttpOnly — 화면의 스크립트가 읽을 수 없어, 스크립트가 주입돼도 토큰이 빠져나가지 않는다.
 *   <li>SameSite=Strict — 다른 사이트에서 보낸 요청에는 실리지 않는다 (CSRF 방지).
 *   <li>Path={context-path}/auth — 재발급, 로그아웃 요청에만 실린다.
 *   <li>Secure — HTTPS 에서만 전송. HTTP 로 띄우는 local 만 끈다 ({@code auth.refresh-cookie.secure}).
 * </ul>
 */
@Component
public class RefreshTokenCookie {

  /** 쿠키 이름 */
  public static final String NAME = "refreshToken";

  private static final String SAME_SITE = "Strict";

  private final boolean secure;
  private final String path;
  private final Duration maxAge;

  public RefreshTokenCookie(
      @Value("${auth.refresh-cookie.secure:true}") boolean secure,
      @Value("${server.servlet.context-path:}") String contextPath,
      @Value("${jwt.session-absolute-timeout-ms}") long sessionAbsoluteTimeoutMs) {
    this.secure = secure;
    this.path = contextPath + "/auth";
    this.maxAge = Duration.ofMillis(sessionAbsoluteTimeoutMs);
  }

  /**
   * 리프레시 토큰 쿠키를 응답에 실어 보낸다
   *
   * <p>쿠키 수명은 세션 절대 만료 시간으로 둔다. 실제 만료는 토큰의 exp 와 Redis TTL 이 결정한다.
   *
   * @param response     HTTP 응답
   * @param refreshToken 리프레시 토큰
   */
  public void write(HttpServletResponse response, String refreshToken) {
    response.addHeader(HttpHeaders.SET_COOKIE, build(refreshToken, maxAge).toString());
  }

  /**
   * 리프레시 토큰 쿠키를 지운다
   *
   * @param response HTTP 응답
   */
  public void clear(HttpServletResponse response) {
    response.addHeader(HttpHeaders.SET_COOKIE, build("", Duration.ZERO).toString());
  }

  private ResponseCookie build(String value, Duration age) {
    return ResponseCookie.from(NAME, value)
        .httpOnly(true)
        .secure(secure)
        .sameSite(SAME_SITE)
        .path(path)
        .maxAge(age)
        .build();
  }
}
