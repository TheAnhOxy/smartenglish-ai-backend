package com.englishsmart.apigateway.security;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JwtClaims {
    private String userId;
    private String role;
    private String email;
    private String displayName;
    private String plan;
    /** Id phiên đăng nhập (claim "sid"), null với token cũ chưa có claim này. */
    private String sessionId;
}
