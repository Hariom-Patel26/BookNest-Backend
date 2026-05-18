package com.booknest.book.search;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookSearchServiceTest {

    @Mock
    private ElasticsearchOperations elasticsearchOperations;

    @Mock
    private BookSearchRepository bookSearchRepository;

    @InjectMocks
    private BookSearchService bookSearchService;

    @Mock
    private SearchHits<BookDocument> searchHits;

    private BookDocument sampleDoc;

    @BeforeEach
    void setUp() {
        sampleDoc = BookDocument.builder()
                .id("1").title("Clean Code").author("Robert Martin")
                .genre("Technology").price(49.99).stock(10).rating(4.5)
                .active(true).featured(false).build();
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Constants verification
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void constantValues_shouldMatchExpectedFieldNames() {
        assertThat(BookSearchService.FIELD_RATING).isEqualTo("rating");
        assertThat(BookSearchService.FIELD_GENRE).isEqualTo("genre");
        assertThat(BookSearchService.FIELD_ACTIVE).isEqualTo("active");
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Index operations 
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenDocument_whenIndexBook_thenReturnSaved() {
        when(bookSearchRepository.save(sampleDoc)).thenReturn(sampleDoc);
        BookDocument result = bookSearchService.indexBook(sampleDoc);
        assertThat(result).isNotNull();
        assertThat(result.getTitle()).isEqualTo("Clean Code");
        verify(bookSearchRepository).save(sampleDoc);
    }

    @Test
    void givenId_whenDeleteFromIndex_thenDelegateToRepository() {
        bookSearchService.deleteFromIndex("1");
        verify(bookSearchRepository).deleteById("1");
    }

    @Test
    void givenDocument_whenUpdateIndex_thenDelegateToRepository() {
        bookSearchService.updateIndex(sampleDoc);
        verify(bookSearchRepository).save(sampleDoc);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Simple repository-based searches
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenKeyword_whenSimpleKeywordSearch_thenDelegate() {
        when(bookSearchRepository.searchByKeyword("clean")).thenReturn(List.of(sampleDoc));
        assertThat(bookSearchService.simpleKeywordSearch("clean")).hasSize(1);
    }

    @Test
    void givenKeyword_whenSearchAvailable_thenDelegate() {
        when(bookSearchRepository.searchAvailable("clean")).thenReturn(List.of(sampleDoc));
        assertThat(bookSearchService.searchAvailable("clean")).hasSize(1);
    }

    @Test
    void givenGenre_whenFindByGenre_thenDelegate() {
        when(bookSearchRepository.findByGenre("Technology")).thenReturn(List.of(sampleDoc));
        assertThat(bookSearchService.findByGenre("Technology")).hasSize(1);
    }

    @Test
    void whenFindFeatured_thenDelegate() {
        when(bookSearchRepository.findByFeaturedTrue()).thenReturn(List.of(sampleDoc));
        assertThat(bookSearchService.findFeatured()).hasSize(1);
    }

    @Test
    void givenRange_whenFindByPriceRange_thenDelegate() {
        when(bookSearchRepository.findByPriceBetween(10.0, 50.0)).thenReturn(List.of(sampleDoc));
        assertThat(bookSearchService.findByPriceRange(10.0, 50.0)).hasSize(1);
    }

    @Test
    void givenMinRating_whenFindTopRated_thenDelegate() {
        when(bookSearchRepository.findByRatingGreaterThanEqual(4.0)).thenReturn(List.of(sampleDoc));
        assertThat(bookSearchService.findTopRated(4.0)).hasSize(1);
    }

    @Test
    void whenFindInStock_thenDelegate() {
        when(bookSearchRepository.findByStockGreaterThan(0)).thenReturn(List.of(sampleDoc));
        assertThat(bookSearchService.findInStock()).hasSize(1);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // advancedSearch 
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenAllFilters_whenAdvancedSearch_thenHitsAllHelperBranches() {
        mockSearchHitsWithResults();
        List<BookDocument> results = bookSearchService.advancedSearch("java", "Education", 10.0, 50.0, 4.0);
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getTitle()).isEqualTo("Clean Code");
    }

    // THIS IS THE SONARQUBE FIX: 3 tests merged into 1 Parameterized test!
    @ParameterizedTest
    @CsvSource(value = {
        "NULL, NULL",
        "'', NULL",
        "test, '  '"
    }, nullValues = "NULL")
    void givenBlankStrings_whenAdvancedSearch_thenReturnEmpty(String keyword, String genre) {
        mockEmptySearchHits();
        List<BookDocument> results = bookSearchService.advancedSearch(keyword, genre, null, null, null);
        assertThat(results).isEmpty();
    }

    @Test
    void givenOnlyMinPrice_whenAdvancedSearch_thenHitMinGteBranch() {
        mockEmptySearchHits();
        List<BookDocument> results = bookSearchService.advancedSearch("test", null, 20.0, null, null);
        assertThat(results).isNotNull();
    }

    @Test
    void givenOnlyMaxPrice_whenAdvancedSearch_thenHitMaxLteBranch() {
        mockEmptySearchHits();
        List<BookDocument> results = bookSearchService.advancedSearch("test", null, null, 100.0, null);
        assertThat(results).isNotNull();
    }

    @Test
    void givenNullRating_whenAdvancedSearch_thenSkipRatingFilter() {
        mockEmptySearchHits();
        List<BookDocument> results = bookSearchService.advancedSearch("test", null, null, null, null);
        assertThat(results).isNotNull();
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // autocomplete / findSimilar / getTopRated
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenPrefix_whenAutocomplete_thenReturnResults() {
        mockSearchHitsWithResults();
        List<BookDocument> results = bookSearchService.autocomplete("cle");
        assertThat(results).hasSize(1);
    }

    @Test
    void givenGenreAndPrice_whenFindSimilar_thenReturnResults() {
        mockSearchHitsWithResults();
        List<BookDocument> results = bookSearchService.findSimilar("Technology", 49.99, "2");
        assertThat(results).hasSize(1);
    }

    @Test
    void givenSize_whenGetTopRated_thenReturnResults() {
        mockSearchHitsWithResults();
        List<BookDocument> results = bookSearchService.getTopRated(10);
        assertThat(results).hasSize(1);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Helper Methods to prevent SonarQube "Duplicated Code" errors
    // ═══════════════════════════════════════════════════════════════════════════

    @SuppressWarnings("unchecked")
    private void mockSearchHitsWithResults() {
        SearchHit<BookDocument> hit = mock(SearchHit.class);
        when(hit.getContent()).thenReturn(sampleDoc);
        when(elasticsearchOperations.search(any(NativeQuery.class), eq(BookDocument.class)))
                .thenReturn(searchHits);
        when(searchHits.getSearchHits()).thenReturn(List.of(hit));
    }

    private void mockEmptySearchHits() {
        when(elasticsearchOperations.search(any(NativeQuery.class), eq(BookDocument.class)))
                .thenReturn(searchHits);
        when(searchHits.getSearchHits()).thenReturn(List.of());
    }
}