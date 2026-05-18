package com.booknest.auth.dto.response;

import com.booknest.auth.entity.User;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponse {

    private int userId;
    private String fullName;
    private String email;
    private String role;
    private String provider;
    private Long mobile;
    private boolean active;

    public static UserResponse from(User user) {
        return UserResponse.builder()
                .userId(user.getUserId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole().name())
                .provider(user.getProvider())
                .mobile(user.getMobile())
                .active(user.isActive())
                .build();
    }
}
