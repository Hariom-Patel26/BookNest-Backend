package com.booknest.book.controller;

import com.booknest.book.search.BookDocument;
import com.booknest.book.search.BookSearchService;
import com.booknest.book.search.IndexSyncListener;
import com.booknest.book.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Dedicated REST endpoints for Elasticsearch-powered search.
 *
 * All endpoints under /api/v1/books/es/
 *
 * These are separate from the main BookController so that:
 *  - ES and MySQL endpoints are clearly distinguished
 *  - ES can be toggled off without breaking the main API
 *  - Advanced search params (genre, priceMin, priceMax, rating) are
 *    composable query params on a single endpoint
 */
@RestController
@RequestMapping("/api/v1/books/es")
@RequiredArgsConstructor
public class BookSearchController {

    private final BookSearchService bookSearchService;
    private final BookRepository bookRepository;
    private final IndexSyncListener indexSyncListener;

    /**
     * Full-text multi-field search using Elasticsearch.
     * Supports fuzziness — typos are tolerated.
     * Falls back gracefully if ES is unavailable.
     *
     * GET /api/v1/books/es/search?keyword=clean+code
     */
    @GetMapping("/search")
    public ResponseEntity<List<BookDocument>> search(@RequestParam String keyword) {
        try {
            return ResponseEntity.ok(bookSearchService.simpleKeywordSearch(keyword));
        } catch (Exception e) {
            // ES down — return empty so the frontend can fall back to MySQL endpoint
            return ResponseEntity.status(HttpStatus.OK).body(List.of());
        }
    }

    /**
     * Search only in-stock + active books.
     *
     * GET /api/v1/books/es/search/available?keyword=harry
     */
    @GetMapping("/search/available")
    public ResponseEntity<List<BookDocument>> searchAvailable(@RequestParam String keyword) {
        try {
            return ResponseEntity.ok(bookSearchService.searchAvailable(keyword));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.OK).body(List.of());
        }
    }

    /**
     * Advanced filtered search combining full-text + genre + price + rating.
     *
     * GET /api/v1/books/es/search/advanced
     *   ?keyword=java
     *   &genre=Technology
     *   &minPrice=100
     *   &maxPrice=500
     *   &minRating=4.0
     */
    @GetMapping("/search/advanced")
    public ResponseEntity<List<BookDocument>> advancedSearch(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) Double minRating) {
        try {
            return ResponseEntity.ok(
                bookSearchService.advancedSearch(keyword, genre, minPrice, maxPrice, minRating));
        } catch (Exception e) {
            // ES down — fall back to MySQL keyword search and convert to BookDocument
            List<BookDocument> fallback = bookRepository
                .searchByKeyword(keyword != null ? keyword : "")
                .stream().map(BookDocument::from).toList();
            return ResponseEntity.status(HttpStatus.OK).body(fallback);
        }
    }

    /**
     * Autocomplete / prefix search for the search bar dropdown.
     *
     * GET /api/v1/books/es/autocomplete?prefix=har
     */
    @GetMapping("/autocomplete")
    public ResponseEntity<List<BookDocument>> autocomplete(@RequestParam String prefix) {
        return ResponseEntity.ok(bookSearchService.autocomplete(prefix));
    }

    /**
     * Find books similar to a given book (same genre, similar price).
     *
     * GET /api/v1/books/es/similar/{bookId}
     */
    @GetMapping("/similar/{bookId}")
    public ResponseEntity<List<BookDocument>> similar(@PathVariable int bookId) {
        return bookRepository.findById(bookId)
            .map(book -> ResponseEntity.ok(
                bookSearchService.findSimilar(
                    book.getGenre(), book.getPrice(), String.valueOf(bookId))))
            .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Top N rated books from Elasticsearch.
     *
     * GET /api/v1/books/es/top-rated?size=10
     */
    @GetMapping("/top-rated")
    public ResponseEntity<List<BookDocument>> topRated(
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(bookSearchService.getTopRated(size));
    }

    /**
     * Trigger a full reindex of all MySQL books into Elasticsearch.
     * Admin-only endpoint.
     *
     * POST /api/v1/books/es/reindex
     */
    @PostMapping("/reindex")
    public ResponseEntity<Map<String,Object>> reindex() {
        List<com.booknest.book.entity.Book> allBooks = bookRepository.findAll();
        List<BookDocument> docs = allBooks.stream()
            .map(BookDocument::from).toList();
        bookSearchService.reindexAll(docs);
        return ResponseEntity.ok(Map.of(
            "message", "Reindex complete",
            "indexed", docs.size()
        ));
    }
}
