package com.booknest.review.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

@FeignClient(name = "BOOK-SERVICE", path = "/api/v1/books")
public interface BookClient {
    @PutMapping("/{bookId}/rating")
    Map<String, String> updateRating(@PathVariable("bookId") int bookId, @RequestParam("rating") double rating);
}
