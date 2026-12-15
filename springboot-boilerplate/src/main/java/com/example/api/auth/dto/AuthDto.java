package com.example.api.auth.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 인증 DTO
 */
public class AuthDto {

  /**
   * 토큰 응답
   */
  @Getter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  @Schema(description = "토큰 응답")
  public static class TokenResponse {

    @Schema(description = "액세스 토큰 (Bearer)")
    private String accessToken;

    /** 응답 본문에는 싣지 않는다. 컨트롤러가 HttpOnly 쿠키로만 내려준다 */
    @JsonIgnore
    @Schema(hidden = true)
    private String refreshToken;

    /**
     * 토큰 응답 생성
     *
     * @param accessToken  액세스 토큰
     * @param refreshToken 리프레시 토큰
     * @return TokenResponse
     */
    public static TokenResponse of(String accessToken, String refreshToken) {
      return TokenResponse.builder()
          .accessToken(accessToken)
          .refreshToken(refreshToken)
          .build();
    }
  }

  /**
   * 로그인 요청
   */
  @Getter
  @Setter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  @Schema(description = "로그인 요청")
  public static class LoginRequest {

    @Schema(description = "이메일", example = "user@example.com")
    @NotBlank(message = "이메일을 입력해주세요.")
    @Email(message = "이메일 형식이 올바르지 않습니다.")
    private String email;

    @Schema(description = "비밀번호")
    @NotBlank(message = "비밀번호를 입력해주세요.")
    private String password;
  }

  /**
   * 회원가입 요청
   */
  @Getter
  @Setter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  @Schema(description = "회원가입 요청")
  public static class RegisterRequest {

    @Schema(description = "이메일", example = "user@example.com")
    @NotBlank(message = "이메일을 입력해주세요.")
    @Email(message = "이메일 형식이 올바르지 않습니다.")
    private String email;

    @Schema(description = "이름", example = "홍길동")
    @NotBlank(message = "이름을 입력해주세요.")
    private String name;

    @Schema(description = "비밀번호 (8자 이상)")
    @NotBlank(message = "비밀번호를 입력해주세요.")
    @Size(min = 8, message = "비밀번호는 8자 이상이어야 합니다.")
    private String password;
  }

  /**
   * 토큰 재발급·로그아웃 요청
   *
   * <p>요청 본문이 아니라 컨트롤러가 리프레시 토큰 쿠키 값을 담아 서비스에 넘긴다
   */
  @Getter
  @Setter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  @Schema(description = "토큰 재발급 요청")
  public static class RefreshRequest {

    /** 리프레시 토큰 (쿠키가 없으면 null) */
    private String refreshToken;
  }

  /**
   * 인증 메일 재발송 요청
   */
  @Getter
  @Setter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  @Schema(description = "인증 메일 재발송 요청")
  public static class ResendVerificationRequest {

    @Schema(description = "이메일", example = "user@example.com")
    @NotBlank(message = "이메일을 입력해주세요.")
    @Email(message = "이메일 형식이 올바르지 않습니다.")
    private String email;
  }

  /**
   * 비밀번호 재설정 요청 (이메일 발송)
   */
  @Getter
  @Setter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  @Schema(description = "비밀번호 재설정 링크 요청")
  public static class PasswordResetRequest {

    @Schema(description = "이메일", example = "user@example.com")
    @NotBlank(message = "이메일을 입력해주세요.")
    @Email(message = "이메일 형식이 올바르지 않습니다.")
    private String email;
  }

  /**
   * 비밀번호 재설정 (새 비밀번호 설정)
   */
  @Getter
  @Setter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  @Schema(description = "비밀번호 재설정 요청")
  public static class PasswordReset {

    @Schema(description = "재설정 토큰")
    @NotBlank(message = "토큰을 입력해주세요.")
    private String token;

    @Schema(description = "새 비밀번호 (8자 이상)")
    @NotBlank(message = "새 비밀번호를 입력해주세요.")
    @Size(min = 8, message = "비밀번호는 8자 이상이어야 합니다.")
    private String newPassword;
  }

  /**
   * 임시 토큰 발급 요청 (local/dev/stg 전용)
   */
  @Getter
  @Setter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  @Schema(description = "임시 토큰 발급 요청 (local/dev/stg 전용)")
  public static class TempTokenRequest {

    @Schema(description = "이메일 (JWT subject)", example = "test@example.com")
    @NotBlank(message = "이메일을 입력해주세요.")
    @Email(message = "이메일 형식이 올바르지 않습니다.")
    private String email;

    /**
     * 정적 팩토리 메서드
     *
     * @param email 이메일
     * @return TempTokenRequest
     */
    public static TempTokenRequest of(String email) {
      return TempTokenRequest.builder()
          .email(email)
          .build();
    }
  }
}
