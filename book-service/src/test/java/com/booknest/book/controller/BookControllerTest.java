package com.booknest.book.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.booknest.book.dto.request.CreateBookRequest;
import com.booknest.book.dto.request.StockUpdateRequest;
import com.booknest.book.dto.request.UpdateBookRequest;
import com.booknest.book.entity.Book;
import com.booknest.book.service.BookService;
import com.fasterxml.jackson.databind.ObjectMapper;

@WebMvcTest(BookController.class)
@AutoConfigureMockMvc(addFilters = false) // CRITICAL: Security bypass
class BookControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BookService bookService;

    @Autowired
    private ObjectMapper objectMapper;

    private Book mockBook;

    @BeforeEach
    void setUp() {
        mockBook = Book.builder()
                .bookId(1)
                .title("Test Book")
                .author("Test Author")
                .isbn("1234567890")
                .genre("Fiction")
                .price(29.99)
                .stock(10)
                .rating(4.0)
                .active(true)
                .build();
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Public GET endpoints
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenBooksExist_whenGetAllBooks_thenReturnOk() throws Exception {
        // Given
        when(bookService.getAllBooks()).thenReturn(List.of(mockBook));

        // When & Then
        mockMvc.perform(get("/api/v1/books"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].title").value("Test Book"));
    }

    @Test
    void givenNoBooks_whenGetAllBooks_thenReturnOkWithEmptyList() throws Exception {
        // Given
        when(bookService.getAllBooks()).thenReturn(Collections.emptyList());

        // When & Then
        mockMvc.perform(get("/api/v1/books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void givenExistingId_whenGetBookById_thenReturnOk() throws Exception {
        // Given
        when(bookService.getBookById(1)).thenReturn(Optional.of(mockBook));

        // When & Then
        mockMvc.perform(get("/api/v1/books/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Test Book"))
                .andExpect(jsonPath("$.bookId").value(1));
    }

    @Test
    void givenNonExistingId_whenGetBookById_thenReturnNotFound() throws Exception {
        // Given
        when(bookService.getBookById(99)).thenReturn(Optional.empty());

        // When & Then
        mockMvc.perform(get("/api/v1/books/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void givenExistingIsbn_whenGetBookByIsbn_thenReturnOk() throws Exception {
        // Given
        when(bookService.getBookByIsbn("1234567890")).thenReturn(Optional.of(mockBook));

        // When & Then
        mockMvc.perform(get("/api/v1/books/isbn/1234567890"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isbn").value("1234567890"));
    }

    @Test
    void givenNonExistingIsbn_whenGetBookByIsbn_thenReturnNotFound() throws Exception {
        // Given
        when(bookService.getBookByIsbn("0000000000")).thenReturn(Optional.empty());

        // When & Then
        mockMvc.perform(get("/api/v1/books/isbn/0000000000"))
                .andExpect(status().isNotFound());
    }

    @Test
    void givenKeyword_whenSearchBooks_thenReturnOk() throws Exception {
        // Given
        when(bookService.searchBooks("test")).thenReturn(List.of(mockBook));

        // When & Then
        mockMvc.perform(get("/api/v1/books/search").param("keyword", "test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Test Book"));
    }

    @Test
    void givenGenre_whenGetByGenre_thenReturnOk() throws Exception {
        // Given
        when(bookService.getByGenre("Fiction")).thenReturn(List.of(mockBook));

        // When & Then
        mockMvc.perform(get("/api/v1/books/genre/Fiction"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].genre").value("Fiction"));
    }

    @Test
    void givenAuthor_whenGetByAuthor_thenReturnOk() throws Exception {
        // Given
        when(bookService.getByAuthor("Test")).thenReturn(List.of(mockBook));

        // When & Then
        mockMvc.perform(get("/api/v1/books/author/Test"))
                .andExpect(status().isOk());
    }

    @Test
    void whenGetFeatured_thenReturnOk() throws Exception {
        // Given
        when(bookService.getFeaturedBooks()).thenReturn(List.of(mockBook));

        // When & Then
        mockMvc.perform(get("/api/v1/books/featured"))
                .andExpect(status().isOk());
    }

    @Test
    void whenGetNewArrivals_thenReturnOk() throws Exception {
        // Given
        when(bookService.getNewArrivals()).thenReturn(List.of(mockBook));

        // When & Then
        mockMvc.perform(get("/api/v1/books/new-arrivals"))
                .andExpect(status().isOk());
    }

    @Test
    void whenGetTopRated_thenReturnOk() throws Exception {
        // Given
        when(bookService.getTopRated()).thenReturn(List.of(mockBook));

        // When & Then
        mockMvc.perform(get("/api/v1/books/top-rated"))
                .andExpect(status().isOk());
    }

    @Test
    void givenPriceRange_whenGetByPriceRange_thenReturnOk() throws Exception {
        // Given
        when(bookService.getByPriceRange(10.0, 50.0)).thenReturn(List.of(mockBook));

        // When & Then
        mockMvc.perform(get("/api/v1/books/price-range")
                .param("min", "10.0").param("max", "50.0"))
                .andExpect(status().isOk());
    }

    @Test
    void whenGetInStock_thenReturnOk() throws Exception {
        // Given
        when(bookService.getInStockBooks()).thenReturn(List.of(mockBook));

        // When & Then
        mockMvc.perform(get("/api/v1/books/in-stock"))
                .andExpect(status().isOk());
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Admin write endpoints — verify exact status codes and constant messages
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenValidRequest_whenAddBook_thenReturnCreated() throws Exception {
        // Given
        CreateBookRequest req = CreateBookRequest.builder()
                .title("New Book").author("Author").price(19.99).stock(5).build();
        when(bookService.addBook(any(CreateBookRequest.class))).thenReturn(mockBook);

        // When & Then
        mockMvc.perform(post("/api/v1/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Test Book"));
    }

    @Test
    void givenValidUpdate_whenUpdateBook_thenReturnOk() throws Exception {
        // Given
        UpdateBookRequest req = UpdateBookRequest.builder().title("Updated").build();
        when(bookService.updateBook(eq(1), any(UpdateBookRequest.class))).thenReturn(mockBook);

        // When & Then
        mockMvc.perform(put("/api/v1/books/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());
    }

    @Test
    void givenExistingId_whenDeleteBook_thenReturnOkWithConstantMsg() throws Exception {
        // Given
        doNothing().when(bookService).deleteBook(1);

        // When & Then
        mockMvc.perform(delete("/api/v1/books/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$." + BookController.MSG_KEY).value(BookController.BOOK_DELETED_MSG));
    }

    @Test
    void givenValidStock_whenUpdateStock_thenReturnOkWithConstantMsg() throws Exception {
        // Given
        StockUpdateRequest req = new StockUpdateRequest();
        req.setStock(50);
        doNothing().when(bookService).updateStock(eq(1), anyInt());

        // When & Then
        mockMvc.perform(put("/api/v1/books/1/stock")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$." + BookController.MSG_KEY).value(BookController.STOCK_UPDATED_MSG));
    }

    @Test
    void givenValidQuantity_whenDecrementStock_thenReturnOkWithConstantMsg() throws Exception {
        // Given
        doNothing().when(bookService).decrementStock(eq(1), anyInt());

        // When & Then
        mockMvc.perform(put("/api/v1/books/1/decrement-stock")
                .param("quantity", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$." + BookController.MSG_KEY).value(BookController.STOCK_DECREMENTED_MSG));
    }

    @Test
    void givenValidQuantity_whenIncrementStock_thenReturnOkWithConstantMsg() throws Exception {
        // Given
        doNothing().when(bookService).incrementStock(eq(1), anyInt());

        // When & Then
        mockMvc.perform(put("/api/v1/books/1/increment-stock")
                .param("quantity", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$." + BookController.MSG_KEY).value(BookController.STOCK_INCREMENTED_MSG));
    }

    @Test
    void givenValidRating_whenUpdateRating_thenReturnOkWithConstantMsg() throws Exception {
        // Given
        doNothing().when(bookService).updateRating(eq(1), anyDouble());

        // When & Then
        mockMvc.perform(put("/api/v1/books/1/rating")
                .param("rating", "4.5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$." + BookController.MSG_KEY).value(BookController.RATING_UPDATED_MSG));
    }
}