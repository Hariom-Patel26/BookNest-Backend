package com.booknest.notification.client;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class AuthClientTest {
    @Test
    void testUserResponse() {
        AuthClient.UserResponse resp1 = new AuthClient.UserResponse();
        resp1.setUserId(1);
        resp1.setEmail("a@b.com");
        resp1.setName("Name");
        resp1.setRole("USER");

        AuthClient.UserResponse resp2 = new AuthClient.UserResponse();
        resp2.setUserId(1);
        resp2.setEmail("a@b.com");
        resp2.setName("Name");
        resp2.setRole("USER");

        assertThat(resp1.getUserId()).isEqualTo(1);
        assertThat(resp1.getEmail()).isEqualTo("a@b.com");
        assertThat(resp1.getName()).isEqualTo("Name");
        assertThat(resp1.getRole()).isEqualTo("USER");

        assertThat(resp1).isEqualTo(resp2).hasSameHashCodeAs(resp2);
        assertThat(resp1.toString()).contains("a@b.com");
    }
}
