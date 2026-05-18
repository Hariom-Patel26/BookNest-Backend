package com.booknest.cart.client;

import com.booknest.cart.dto.BookDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Talks to book-service over Eureka.
 * The name "book-service" matches spring.application.name in book-service's
 * application.yml — Spring Cloud LoadBalancer resolves it.
 */
@FeignClient(name = "book-service")
public interface BookClient {

    @GetMapping("/api/v1/books/mystery-box/random")
    List<BookDto> getRandomByGenre(@RequestParam("genre") String genre,
                                   @RequestParam("count") int count);
}
