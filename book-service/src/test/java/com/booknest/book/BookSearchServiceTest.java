package com.booknest.book;

import com.booknest.book.search.BookDocument;
import com.booknest.book.search.BookSearchRepository;
import com.booknest.book.search.BookSearchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;

import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookSearchServiceTest {

    @Mock BookSearchRepository bookSearchRepository;
    @Mock ElasticsearchOperations elasticsearchOperations;
    @InjectMocks BookSearchService bookSearchService;

    private BookDocument sampleDoc;

    @BeforeEach
    void setUp() {
        sampleDoc = BookDocument.builder()
            .id("1").title("Clean Code").author("Robert Martin")
            .genre("Technology").price(49.99).stock(10)
            .rating(4.5).active(true).featured(false).build();
    }

    @Test
    void indexBook_savesDocument() {
        when(bookSearchRepository.save(sampleDoc)).thenReturn(sampleDoc);
        BookDocument result = bookSearchService.indexBook(sampleDoc);
        assertThat(result.getTitle()).isEqualTo("Clean Code");
        verify(bookSearchRepository).save(sampleDoc);
    }

    @Test
    void simpleKeywordSearch_returnsResults() {
        when(bookSearchRepository.searchByKeyword("clean")).thenReturn(List.of(sampleDoc));
        List<BookDocument> results = bookSearchService.simpleKeywordSearch("clean");
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getTitle()).isEqualTo("Clean Code");
    }

    @Test
    void simpleKeywordSearch_noResults() {
        when(bookSearchRepository.searchByKeyword("xyz123")).thenReturn(List.of());
        List<BookDocument> results = bookSearchService.simpleKeywordSearch("xyz123");
        assertThat(results).isEmpty();
    }

    @Test
    void searchAvailable_returnsInStockBooks() {
        when(bookSearchRepository.searchAvailable("code")).thenReturn(List.of(sampleDoc));
        List<BookDocument> results = bookSearchService.searchAvailable("code");
        assertThat(results).hasSize(1);
    }

    @Test
    void findByGenre_returnsCorrectGenre() {
        when(bookSearchRepository.findByGenre("Technology")).thenReturn(List.of(sampleDoc));
        List<BookDocument> results = bookSearchService.findByGenre("Technology");
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getGenre()).isEqualTo("Technology");
    }

    @Test
    void findFeatured_returnsFeaturedOnly() {
        BookDocument featured = BookDocument.builder()
            .id("2").title("Featured Book").featured(true).build();
        when(bookSearchRepository.findByFeaturedTrue()).thenReturn(List.of(featured));
        List<BookDocument> results = bookSearchService.findFeatured();
        assertThat(results.get(0).isFeatured()).isTrue();
    }

    @Test
    void findByPriceRange_returnsCorrectRange() {
        when(bookSearchRepository.findByPriceBetween(30.0, 60.0)).thenReturn(List.of(sampleDoc));
        List<BookDocument> results = bookSearchService.findByPriceRange(30.0, 60.0);
        assertThat(results).hasSize(1);
    }

    @Test
    void deleteFromIndex_callsRepository() {
        bookSearchService.deleteFromIndex("1");
        verify(bookSearchRepository).deleteById("1");
    }
}
