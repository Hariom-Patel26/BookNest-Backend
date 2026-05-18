package com.booknest.review.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.Map;

@FeignClient(name = "ORDER-SERVICE", path = "/api/v1/orders")
public interface OrderClient {
    @GetMapping("/user/{userId}")
    List<Map<String, Object>> getOrdersByUser(@PathVariable("userId") int userId);
}
