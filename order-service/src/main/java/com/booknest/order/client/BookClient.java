package com.booknest.order.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

@FeignClient(name = "book-service", path = "/api/v1/books")
public interface BookClient {

    @PutMapping("/{bookId}/decrement-stock")
    Map<String, String> decrementStock(
            @PathVariable("bookId") Integer bookId,
            @RequestParam("quantity") int quantity);

    @PutMapping("/{bookId}/increment-stock")
    Map<String, String> incrementStock(
            @PathVariable("bookId") Integer bookId,
            @RequestParam("quantity") int quantity);
}
