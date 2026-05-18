package com.booknest.notification.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import lombok.Data;

@FeignClient(name = "auth-service", path = "/api/v1/auth")
public interface AuthClient {

    @GetMapping("/users/{userId}")
    UserResponse getUserById(@PathVariable("userId") int userId);

    @Data
    class UserResponse {
        private Integer userId;
        private String email;
        private String name;
        private String role;
    }
}
