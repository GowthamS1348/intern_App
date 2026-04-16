package com.messenger.dto;

import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuthResponse {
    private Long userId;
    private String username;
    private String email;
    private String fullName;
    private String token;       // ✅ JWT token
    private String message;
    private LocalDateTime loginAt;
}
