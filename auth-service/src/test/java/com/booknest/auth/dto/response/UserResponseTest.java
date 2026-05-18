package com.booknest.auth.dto.response;

import com.booknest.auth.entity.User;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserResponseTest {

    @Test
    void from_mapsUserToUserResponse() {
        User user = User.builder()
                .userId(1)
                .fullName("John Doe")
                .email("john@example.com")
                .role(User.Role.CUSTOMER)
                .provider("LOCAL")
                .mobile(1234567890L)
                .active(true)
                .build();

        UserResponse response = UserResponse.from(user);

        assertThat(response.getUserId()).isEqualTo(user.getUserId());
        assertThat(response.getFullName()).isEqualTo(user.getFullName());
        assertThat(response.getEmail()).isEqualTo(user.getEmail());
        assertThat(response.getRole()).isEqualTo("CUSTOMER");
        assertThat(response.getProvider()).isEqualTo(user.getProvider());
        assertThat(response.getMobile()).isEqualTo(user.getMobile());
        assertThat(response.isActive()).isTrue();
    }

    @Test
    void noArgsConstructor_works() {
        UserResponse response = new UserResponse();
        assertThat(response).isNotNull();
    }

    @Test
    void allArgsConstructor_works() {
        UserResponse response = new UserResponse(1, "Name", "email", "ROLE", "PROV", 123L, true);
        assertThat(response.getUserId()).isEqualTo(1);
    }
}
