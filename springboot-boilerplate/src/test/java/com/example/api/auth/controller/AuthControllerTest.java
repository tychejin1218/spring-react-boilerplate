package com.example.api.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.api.auth.component.RefreshTokenCookie;
import com.example.api.auth.dto.AuthDto;
import com.example.api.auth.service.AuthService;
import com.example.api.common.exception.ApiException;
import com.example.api.common.type.ApiStatus;
import com.example.api.support.IntegrationTestSupport;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

/**
 * 인증 컨트롤러 테스트
 */
@SpringBootTest
@ActiveProfiles("local")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("인증 컨트롤러 테스트")
class AuthControllerTest extends IntegrationTestSupport {

  @Autowired
  private WebApplicationContext wac;

  @Autowired
  private ObjectMapper objectMapper;

  @MockitoBean
  private AuthService authService;

  private MockMvc mockMvc;

  @BeforeEach
  void setup() {
    this.mockMvc = MockMvcBuilders.webAppContextSetup(wac).build();
  }

  @Test
  @Order(1)
  @DisplayName("POST /auth/login - 성공")
  void login_success() throws Exception {
    // given
    AuthDto.LoginRequest request = AuthDto.LoginRequest.builder()
        .email("test@example.com")
        .password("password123")
        .build();
    AuthDto.TokenResponse tokenResponse = AuthDto.TokenResponse.builder()
        .accessToken("accessToken")
        .refreshToken("refreshToken")
        .build();
    given(authService.login(any())).willReturn(tokenResponse);

    // when & then
    mockMvc.perform(post("/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.statusCode").value("OK"))
        .andExpect(jsonPath("$.data.accessToken").value("accessToken"))
        // 리프레시 토큰은 본문에 싣지 않고 HttpOnly 쿠키로만 내려준다
        .andExpect(jsonPath("$.data.refreshToken").doesNotExist())
        .andExpect(cookie().value(RefreshTokenCookie.NAME, "refreshToken"))
        .andExpect(cookie().httpOnly(RefreshTokenCookie.NAME, true))
        .andExpect(cookie().sameSite(RefreshTokenCookie.NAME, "Strict"))
        .andExpect(cookie().path(RefreshTokenCookie.NAME, "/api/auth"));
  }

  @Test
  @Order(2)
  @DisplayName("POST /auth/login - 인증 실패")
  void login_unauthorized() throws Exception {
    // given
    AuthDto.LoginRequest request = AuthDto.LoginRequest.builder()
        .email("test@example.com")
        .password("wrongPassword")
        .build();
    willThrow(new ApiException(ApiStatus.AUTH_LOGIN_FAILED))
        .given(authService).login(any());

    // when & then
    mockMvc.perform(post("/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.statusCode").value("AUTH_LOGIN_FAILED"));
  }

  @Test
  @Order(3)
  @DisplayName("POST /auth/logout - 쿠키의 리프레시 토큰으로 로그아웃하고 쿠키를 지운다")
  void logout_success() throws Exception {
    // given
    willDoNothing().given(authService).logout(any(), any());

    // when & then
    mockMvc.perform(post("/auth/logout")
            .cookie(new Cookie(RefreshTokenCookie.NAME, "refreshToken")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.statusCode").value("OK"))
        .andExpect(cookie().maxAge(RefreshTokenCookie.NAME, 0));

    ArgumentCaptor<AuthDto.RefreshRequest> captor =
        ArgumentCaptor.forClass(AuthDto.RefreshRequest.class);
    verify(authService).logout(captor.capture(), any());
    assertThat(captor.getValue().getRefreshToken()).isEqualTo("refreshToken");
  }

  @Test
  @Order(4)
  @DisplayName("POST /auth/logout - 쿠키가 없어도 성공으로 응답한다")
  void logout_withoutCookie() throws Exception {
    willDoNothing().given(authService).logout(any(), any());

    mockMvc.perform(post("/auth/logout"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.statusCode").value("OK"));
  }

  @Test
  @Order(5)
  @DisplayName("POST /auth/token/refresh - 쿠키의 리프레시 토큰으로 재발급하고 새 쿠키를 내려준다")
  void refresh_success() throws Exception {
    // given
    AuthDto.TokenResponse tokenResponse = AuthDto.TokenResponse.builder()
        .accessToken("newAccessToken")
        .refreshToken("newRefreshToken")
        .build();
    given(authService.refresh(any())).willReturn(tokenResponse);

    // when & then
    mockMvc.perform(post("/auth/token/refresh")
            .cookie(new Cookie(RefreshTokenCookie.NAME, "refreshToken")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.statusCode").value("OK"))
        .andExpect(jsonPath("$.data.accessToken").value("newAccessToken"))
        .andExpect(jsonPath("$.data.refreshToken").doesNotExist())
        .andExpect(cookie().value(RefreshTokenCookie.NAME, "newRefreshToken"))
        .andExpect(cookie().httpOnly(RefreshTokenCookie.NAME, true));

    ArgumentCaptor<AuthDto.RefreshRequest> captor =
        ArgumentCaptor.forClass(AuthDto.RefreshRequest.class);
    verify(authService).refresh(captor.capture());
    assertThat(captor.getValue().getRefreshToken()).isEqualTo("refreshToken");
  }

  @Test
  @Order(6)
  @DisplayName("POST /auth/token/refresh - 쿠키가 없으면 401 이고 쿠키를 새로 내려주지 않는다")
  void refresh_withoutCookie() throws Exception {
    willThrow(new ApiException(ApiStatus.AUTH_REFRESH_TOKEN_INVALID))
        .given(authService).refresh(any());

    mockMvc.perform(post("/auth/token/refresh"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.statusCode").value("AUTH_REFRESH_TOKEN_INVALID"))
        .andExpect(cookie().doesNotExist(RefreshTokenCookie.NAME));
  }
}
