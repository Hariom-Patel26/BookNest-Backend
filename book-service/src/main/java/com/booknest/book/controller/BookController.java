package com.booknest.book.controller;

import com.booknest.book.dto.request.CreateBookRequest;
import com.booknest.book.dto.request.StockUpdateRequest;
import com.booknest.book.dto.request.UpdateBookRequest;
import com.booknest.book.dto.response.BookResponse;
import com.booknest.book.entity.Book;
import com.booknest.book.exception.BookException;
import com.booknest.book.service.BookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/books")
@RequiredArgsConstructor
public class BookController {

    // SonarQube Fixes: Constants for Magic Strings
    public static final String BOOK_DELETED_MSG = "Book deleted successfully";
    public static final String STOCK_UPDATED_MSG = "Stock updated";
    public static final String STOCK_DECREMENTED_MSG = "Stock decremented";
    public static final String STOCK_INCREMENTED_MSG = "Stock incremented";
    public static final String RATING_UPDATED_MSG = "Rating updated";
    public static final String MSG_KEY = "message";
    public static final String BOOK_NOT_FOUND_MSG = "Book not found: "; // Compilation Fix

    private final BookService bookService;

    // ─── Public Endpoints ────────────────────────────────────────────────────

    @GetMapping
    public ResponseEntity<List<BookResponse>> getAllBooks() {
        List<BookResponse> books = bookService.getAllBooks()
            .stream().map(BookResponse::from).toList();
        return ResponseEntity.status(HttpStatus.OK).body(books);
    }

    @GetMapping("/{bookId}")
    public ResponseEntity<BookResponse> getBookById(@PathVariable int bookId) {
        Book book = bookService.getBookById(bookId)
            .orElseThrow(() -> new BookException.BookNotFoundException(BOOK_NOT_FOUND_MSG + bookId));
        return ResponseEntity.status(HttpStatus.OK).body(BookResponse.from(book));
    }

    @GetMapping("/isbn/{isbn}")
    public ResponseEntity<BookResponse> getBookByIsbn(@PathVariable String isbn) {
        Book book = bookService.getBookByIsbn(isbn)
            .orElseThrow(() -> new BookException.BookNotFoundException("Book not found with ISBN: " + isbn));
        return ResponseEntity.status(HttpStatus.OK).body(BookResponse.from(book));
    }

    @GetMapping("/search")
    public ResponseEntity<List<BookResponse>> searchBooks(@RequestParam String keyword) {
        return ResponseEntity.status(HttpStatus.OK).body(
            bookService.searchBooks(keyword).stream().map(BookResponse::from).toList());
    }

    @GetMapping("/genre/{genre}")
    public ResponseEntity<List<BookResponse>> getByGenre(@PathVariable String genre) {
        return ResponseEntity.status(HttpStatus.OK).body(
            bookService.getByGenre(genre).stream().map(BookResponse::from).toList());
    }

    @GetMapping("/author/{author}")
    public ResponseEntity<List<BookResponse>> getByAuthor(@PathVariable String author) {
        return ResponseEntity.status(HttpStatus.OK).body(
            bookService.getByAuthor(author).stream().map(BookResponse::from).toList());
    }

    @GetMapping("/featured")
    public ResponseEntity<List<BookResponse>> getFeatured() {
        return ResponseEntity.status(HttpStatus.OK).body(
            bookService.getFeaturedBooks().stream().map(BookResponse::from).toList());
    }

    @GetMapping("/new-arrivals")
    public ResponseEntity<List<BookResponse>> getNewArrivals() {
        return ResponseEntity.status(HttpStatus.OK).body(
            bookService.getNewArrivals().stream().map(BookResponse::from).toList());
    }

    @GetMapping("/top-rated")
    public ResponseEntity<List<BookResponse>> getTopRated() {
        return ResponseEntity.status(HttpStatus.OK).body(
            bookService.getTopRated().stream().map(BookResponse::from).toList());
    }

    @GetMapping("/price-range")
    public ResponseEntity<List<BookResponse>> getByPriceRange(
            @RequestParam double min, @RequestParam double max) {
        return ResponseEntity.status(HttpStatus.OK).body(
            bookService.getByPriceRange(min, max).stream().map(BookResponse::from).toList());
    }

    @GetMapping("/in-stock")
    public ResponseEntity<List<BookResponse>> getInStock() {
        return ResponseEntity.status(HttpStatus.OK).body(
            bookService.getInStockBooks().stream().map(BookResponse::from).toList());
    }
    
    /**
     * Returns N random, in-stock books from a given genre.
     * Used by cart-service (via Feign) to build a Mystery Box.
     *
     * Example: GET /api/v1/books/mystery-box/random?genre=Fiction&count=3
     */
    @GetMapping("/mystery-box/random")
    public ResponseEntity<List<Book>> getRandomByGenre(
            @RequestParam String genre,
            @RequestParam(defaultValue = "3") int count) {
        return ResponseEntity.ok(bookService.getRandomBooksByGenre(genre, count));
    }

    // ─── Admin Endpoints ─────────────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<BookResponse> addBook(@Valid @RequestBody CreateBookRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(BookResponse.from(bookService.addBook(request)));
    }

    @PutMapping("/{bookId}")
    public ResponseEntity<BookResponse> updateBook(
            @PathVariable int bookId,
            @RequestBody UpdateBookRequest request) {
        return ResponseEntity.status(HttpStatus.OK).body(BookResponse.from(bookService.updateBook(bookId, request)));
    }

    @DeleteMapping("/{bookId}")
    public ResponseEntity<Map<String,String>> deleteBook(@PathVariable int bookId) {
        bookService.deleteBook(bookId);
        return ResponseEntity.status(HttpStatus.OK).body(Map.of(MSG_KEY, BOOK_DELETED_MSG));
    }

    @PutMapping("/{bookId}/stock")
    public ResponseEntity<Map<String,String>> updateStock(
            @PathVariable int bookId,
            @Valid @RequestBody StockUpdateRequest request) {
        bookService.updateStock(bookId, request.getStock());
        return ResponseEntity.status(HttpStatus.OK).body(Map.of(MSG_KEY, STOCK_UPDATED_MSG));
    }

    @PutMapping("/{bookId}/decrement-stock")
    public ResponseEntity<Map<String,String>> decrementStock(
            @PathVariable int bookId,
            @RequestParam int quantity) {
        bookService.decrementStock(bookId, quantity);
        return ResponseEntity.status(HttpStatus.OK).body(Map.of(MSG_KEY, STOCK_DECREMENTED_MSG));
    }

    @PutMapping("/{bookId}/increment-stock")
    public ResponseEntity<Map<String,String>> incrementStock(
            @PathVariable int bookId,
            @RequestParam int quantity) {
        bookService.incrementStock(bookId, quantity);
        return ResponseEntity.status(HttpStatus.OK).body(Map.of(MSG_KEY, STOCK_INCREMENTED_MSG));
    }

    @PutMapping("/{bookId}/rating")
    public ResponseEntity<Map<String,String>> updateRating(
            @PathVariable int bookId,
            @RequestParam double rating) {
        bookService.updateRating(bookId, rating);
        return ResponseEntity.status(HttpStatus.OK).body(Map.of(MSG_KEY, RATING_UPDATED_MSG));
    }
}