package com.booknest.book.controller;

import com.booknest.book.entity.Book;
import com.booknest.book.repository.BookRepository;
import com.booknest.book.search.BookDocument;
import com.booknest.book.search.BookSearchService;
import com.booknest.book.search.IndexSyncListener;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BookSearchController.class)
@AutoConfigureMockMvc(addFilters = false) // CRITICAL: Security bypass
class BookSearchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BookSearchService bookSearchService;

    @MockBean
    private BookRepository bookRepository;

    @MockBean
    private IndexSyncListener indexSyncListener;

    private BookDocument sampleDoc;
    private Book sampleBook;

    @BeforeEach
    void setUp() {
        sampleDoc = BookDocument.builder()
                .id("1").title("Clean Code").author("Robert Martin")
                .genre("Technology").price(49.99).stock(10).rating(4.5)
                .active(true).featured(false).build();

        sampleBook = Book.builder()
                .bookId(1).title("Clean Code").author("Robert Martin")
                .genre("Technology").price(49.99).stock(10).rating(4.5)
                .active(true).build();
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // /search — simple keyword search with ES fallback
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenEsUp_whenSearch_thenReturnOk() throws Exception {
        // Given
        when(bookSearchService.simpleKeywordSearch("clean")).thenReturn(List.of(sampleDoc));

        // When & Then
        mockMvc.perform(get("/api/v1/books/es/search").param("keyword", "clean"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Clean Code"));
    }

    @Test
    void givenEsDown_whenSearch_thenReturnOkWithEmptyList() throws Exception {
        // Given — ES throws, catch block returns empty with explicit OK status
        when(bookSearchService.simpleKeywordSearch("clean"))
                .thenThrow(new RuntimeException("ES Down"));

        // When & Then
        mockMvc.perform(get("/api/v1/books/es/search").param("keyword", "clean"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // /search/available — available books search with ES fallback
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenEsUp_whenSearchAvailable_thenReturnOk() throws Exception {
        // Given
        when(bookSearchService.searchAvailable("harry")).thenReturn(List.of(sampleDoc));

        // When & Then
        mockMvc.perform(get("/api/v1/books/es/search/available").param("keyword", "harry"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Clean Code"));
    }

    @Test
    void givenEsDown_whenSearchAvailable_thenReturnOkWithEmptyList() throws Exception {
        // Given — ES throws, catch block returns empty with explicit OK status
        when(bookSearchService.searchAvailable("harry"))
                .thenThrow(new RuntimeException("ES Down"));

        // When & Then
        mockMvc.perform(get("/api/v1/books/es/search/available").param("keyword", "harry"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // /search/advanced — advanced search with MySQL fallback
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenEsUp_whenAdvancedSearch_thenReturnOk() throws Exception {
        // Given
        when(bookSearchService.advancedSearch("java", "Technology", 10.0, 50.0, 4.0))
                .thenReturn(List.of(sampleDoc));

        // When & Then
        mockMvc.perform(get("/api/v1/books/es/search/advanced")
                .param("keyword", "java")
                .param("genre", "Technology")
                .param("minPrice", "10.0")
                .param("maxPrice", "50.0")
                .param("minRating", "4.0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Clean Code"));
    }

    @Test
    void givenEsDown_whenAdvancedSearchWithKeyword_thenFallbackToMySql() throws Exception {
        // Given — ES throws, controller falls back to MySQL via bookRepository
        when(bookSearchService.advancedSearch(anyString(), any(), any(), any(), any()))
                .thenThrow(new RuntimeException("ES Down"));
        when(bookRepository.searchByKeyword("java")).thenReturn(List.of(sampleBook));

        // When & Then
        mockMvc.perform(get("/api/v1/books/es/search/advanced").param("keyword", "java"))
                .andExpect(status().isOk());
    }

    @Test
    void givenEsDown_whenAdvancedSearchWithNullKeyword_thenFallbackWithEmptyString() throws Exception {
        // Given — null keyword in fallback path uses "" for MySQL search
        when(bookSearchService.advancedSearch(isNull(), any(), any(), any(), any()))
                .thenThrow(new RuntimeException("ES Down"));
        when(bookRepository.searchByKeyword("")).thenReturn(List.of(sampleBook));

        // When & Then
        mockMvc.perform(get("/api/v1/books/es/search/advanced"))
                .andExpect(status().isOk());
    }

    @Test
    void givenNoParams_whenAdvancedSearch_thenReturnOk() throws Exception {
        // Given — all params optional
        when(bookSearchService.advancedSearch(isNull(), isNull(), isNull(), isNull(), isNull()))
                .thenReturn(List.of());

        // When & Then
        mockMvc.perform(get("/api/v1/books/es/search/advanced"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // /autocomplete
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenPrefix_whenAutocomplete_thenReturnOk() throws Exception {
        // Given
        when(bookSearchService.autocomplete("cle")).thenReturn(List.of(sampleDoc));

        // When & Then
        mockMvc.perform(get("/api/v1/books/es/autocomplete").param("prefix", "cle"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Clean Code"));
    }



    @Test
    void givenExistingBook_whenSimilar_thenReturnOk() throws Exception {
        // Given
        when(bookRepository.findById(1)).thenReturn(Optional.of(sampleBook));
        when(bookSearchService.findSimilar("Technology", 49.99, "1"))
                .thenReturn(List.of(sampleDoc));

        // When & Then
        mockMvc.perform(get("/api/v1/books/es/similar/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Clean Code"));
    }

    @Test
    void givenNonExistingBook_whenSimilar_thenReturn404() throws Exception {
        // Given
        when(bookRepository.findById(99)).thenReturn(Optional.empty());

        // When & Then
        mockMvc.perform(get("/api/v1/books/es/similar/99"))
                .andExpect(status().isNotFound());
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // /top-rated
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenDefaultSize_whenTopRated_thenReturnOk() throws Exception {
        // Given — default size = 10
        when(bookSearchService.getTopRated(10)).thenReturn(List.of(sampleDoc));

        // When & Then
        mockMvc.perform(get("/api/v1/books/es/top-rated"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].rating").value(4.5));
    }

    @Test
    void givenCustomSize_whenTopRated_thenReturnOk() throws Exception {
        // Given
        when(bookSearchService.getTopRated(5)).thenReturn(List.of(sampleDoc));

        // When & Then
        mockMvc.perform(get("/api/v1/books/es/top-rated").param("size", "5"))
                .andExpect(status().isOk());
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // /reindex
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void whenReindex_thenReturnOkWithCount() throws Exception {
        // Given
        when(bookRepository.findAll()).thenReturn(List.of(sampleBook));

        // When & Then
        mockMvc.perform(post("/api/v1/books/es/reindex"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Reindex complete"))
                .andExpect(jsonPath("$.indexed").value(1));

        verify(bookSearchService).reindexAll(anyList());
    }

    @Test
    void givenNoBooksInDb_whenReindex_thenReturnOkWithZeroCount() throws Exception {
        // Given
        when(bookRepository.findAll()).thenReturn(List.of());

        // When & Then
        mockMvc.perform(post("/api/v1/books/es/reindex"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.indexed").value(0));
    }
}
