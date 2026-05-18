package com.booknest.book.service;

import com.booknest.book.dto.request.CreateBookRequest;
import com.booknest.book.dto.request.UpdateBookRequest;
import com.booknest.book.entity.Book;
import com.booknest.book.exception.BookException;
import com.booknest.book.repository.BookRepository;
import com.booknest.book.search.BookDocument;
import com.booknest.book.search.BookSearchService;
import com.booknest.book.search.IndexSyncListener;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookServiceImplTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private BookSearchService bookSearchService;

    @Mock
    private IndexSyncListener indexSyncListener;

    @InjectMocks
    private BookServiceImpl bookService;

    private Book mockBook;
    private CreateBookRequest createRequest;
    private UpdateBookRequest updateRequest;

    @BeforeEach
    void setUp() {
        mockBook = Book.builder()
                .bookId(1)
                .title("Test Book")
                .author("Test Author")
                .isbn("1234567890")
                .genre("Fiction")
                .publisher("TestPub")
                .price(29.99)
                .stock(10)
                .rating(4.0)
                .active(true)
                .featured(false)
                .build();

        createRequest = CreateBookRequest.builder()
                .title("Test Book")
                .author("Test Author")
                .isbn("1234567890")
                .genre("Fiction")
                .publisher("TestPub")
                .price(29.99)
                .stock(10)
                .description("A test book")
                .coverImageUrl("http://example.com/img.jpg")
                .publishedDate(LocalDate.of(2025, 1, 1))
                .build();

        updateRequest = UpdateBookRequest.builder()
                .title("Updated Title")
                .price(39.99)
                .build();
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // addBook
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenValidRequest_whenAddBook_thenSaveAndIndex() {
        // Given
        when(bookRepository.existsByIsbn("1234567890")).thenReturn(false);
        when(bookRepository.save(any(Book.class))).thenReturn(mockBook);

        // When
        Book result = bookService.addBook(createRequest);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getTitle()).isEqualTo("Test Book");
        verify(bookRepository).save(any(Book.class));
        verify(indexSyncListener).onBookSaved(mockBook);
    }

    @Test
    void givenNullIsbn_whenAddBook_thenSkipDuplicateCheck() {
        // Given — ISBN is null so existsByIsbn should NOT be called
        CreateBookRequest noIsbn = CreateBookRequest.builder()
                .title("No ISBN Book").author("Author").price(10).stock(5).build();
        when(bookRepository.save(any(Book.class))).thenReturn(mockBook);

        // When
        Book result = bookService.addBook(noIsbn);

        // Then
        assertThat(result).isNotNull();
        verify(bookRepository, never()).existsByIsbn(anyString());
        verify(indexSyncListener).onBookSaved(any(Book.class));
    }

    @Test
    void givenDuplicateIsbn_whenAddBook_thenThrowWithConstantMessage() {
        // Given
        when(bookRepository.existsByIsbn("1234567890")).thenReturn(true);

        // When & Then
        assertThatThrownBy(() -> bookService.addBook(createRequest))
                .isInstanceOf(BookException.DuplicateIsbnException.class)
                .hasMessageStartingWith(BookServiceImpl.DUPLICATE_ISBN_MSG)
                .hasMessageContaining("1234567890");
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // updateBook
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenExistingBook_whenUpdateAllFields_thenSaveAllChanges() {
        // Given — provide every nullable field
        UpdateBookRequest fullUpdate = UpdateBookRequest.builder()
                .title("New").author("New Auth").genre("Sci-Fi").publisher("NewPub")
                .price(50.0).description("desc").coverImageUrl("url").isbn("new-isbn")
                .publishedDate(LocalDate.of(2026, 1, 1)).stock(99)
                .featured(true).active(false)
                .build();
        when(bookRepository.findById(1)).thenReturn(Optional.of(mockBook));
        when(bookRepository.save(any(Book.class))).thenReturn(mockBook);

        // When
        bookService.updateBook(1, fullUpdate);

        // Then — verify every field was set on the entity
        assertThat(mockBook.getTitle()).isEqualTo("New");
        assertThat(mockBook.getAuthor()).isEqualTo("New Auth");
        assertThat(mockBook.getGenre()).isEqualTo("Sci-Fi");
        assertThat(mockBook.getPublisher()).isEqualTo("NewPub");
        assertThat(mockBook.getPrice()).isEqualTo(50.0);
        assertThat(mockBook.getDescription()).isEqualTo("desc");
        assertThat(mockBook.getCoverImageUrl()).isEqualTo("url");
        assertThat(mockBook.getIsbn()).isEqualTo("new-isbn");
        assertThat(mockBook.getStock()).isEqualTo(99);
        assertThat(mockBook.isFeatured()).isTrue();
        assertThat(mockBook.isActive()).isFalse();
        verify(indexSyncListener).onBookSaved(any(Book.class));
    }

    @Test
    void givenExistingBook_whenUpdateWithAllNulls_thenNoFieldsChange() {
        // Given — empty update request
        UpdateBookRequest emptyUpdate = UpdateBookRequest.builder().build();
        when(bookRepository.findById(1)).thenReturn(Optional.of(mockBook));
        when(bookRepository.save(any(Book.class))).thenReturn(mockBook);

        // When
        bookService.updateBook(1, emptyUpdate);

        // Then — original values preserved
        assertThat(mockBook.getTitle()).isEqualTo("Test Book");
        assertThat(mockBook.getAuthor()).isEqualTo("Test Author");
    }

    @Test
    void givenNonExistingId_whenUpdateBook_thenThrowWithConstantMessage() {
        // Given
        when(bookRepository.findById(99)).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> bookService.updateBook(99, updateRequest))
                .isInstanceOf(BookException.BookNotFoundException.class)
                .hasMessageStartingWith(BookServiceImpl.BOOK_NOT_FOUND_MSG)
                .hasMessageContaining("99");
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // deleteBook
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenExistingId_whenDeleteBook_thenDeleteAndDeindex() {
        // Given
        when(bookRepository.existsById(1)).thenReturn(true);

        // When
        bookService.deleteBook(1);

        // Then
        verify(bookRepository).deleteById(1);
        verify(indexSyncListener).onBookDeleted(1);
    }

    @Test
    void givenNonExistingId_whenDeleteBook_thenThrowWithConstantMessage() {
        // Given
        when(bookRepository.existsById(99)).thenReturn(false);

        // When & Then
        assertThatThrownBy(() -> bookService.deleteBook(99))
                .isInstanceOf(BookException.BookNotFoundException.class)
                .hasMessageStartingWith(BookServiceImpl.BOOK_NOT_FOUND_MSG);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // updateStock
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenValidId_whenUpdateStock_thenSetAndSync() {
        // Given
        when(bookRepository.findById(1)).thenReturn(Optional.of(mockBook));
        when(bookRepository.save(any(Book.class))).thenReturn(mockBook);

        // When
        bookService.updateStock(1, 42);

        // Then
        assertThat(mockBook.getStock()).isEqualTo(42);
        verify(indexSyncListener).onBookSaved(any(Book.class));
    }

    @Test
    void givenNonExistingId_whenUpdateStock_thenThrow() {
        // Given
        when(bookRepository.findById(99)).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> bookService.updateStock(99, 10))
                .isInstanceOf(BookException.BookNotFoundException.class)
                .hasMessageStartingWith(BookServiceImpl.BOOK_NOT_FOUND_MSG);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // decrementStock
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenSufficientStock_whenDecrementStock_thenReduce() {
        // Given
        when(bookRepository.findById(1)).thenReturn(Optional.of(mockBook));
        when(bookRepository.save(any(Book.class))).thenReturn(mockBook);

        // When
        bookService.decrementStock(1, 3);

        // Then
        assertThat(mockBook.getStock()).isEqualTo(7);
    }

    @Test
    void givenExactStock_whenDecrementStock_thenReduceToZero() {
        // Given — boundary: decrement exact stock amount
        when(bookRepository.findById(1)).thenReturn(Optional.of(mockBook));
        when(bookRepository.save(any(Book.class))).thenReturn(mockBook);

        // When
        bookService.decrementStock(1, 10);

        // Then
        assertThat(mockBook.getStock()).isZero();
    }

    @Test
    void givenInsufficientStock_whenDecrementStock_thenThrowWithConstantMessage() {
        // Given
        when(bookRepository.findById(1)).thenReturn(Optional.of(mockBook));

        // When & Then
        assertThatThrownBy(() -> bookService.decrementStock(1, 15))
                .isInstanceOf(BookException.InsufficientStockException.class)
                .hasMessageStartingWith(BookServiceImpl.INSUFFICIENT_STOCK_MSG)
                .hasMessageContaining("Test Book");
    }

    @Test
    void givenNonExistingId_whenDecrementStock_thenThrow() {
        // Given
        when(bookRepository.findById(99)).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> bookService.decrementStock(99, 1))
                .isInstanceOf(BookException.BookNotFoundException.class);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // incrementStock
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenValidId_whenIncrementStock_thenIncrease() {
        // Given
        when(bookRepository.findById(1)).thenReturn(Optional.of(mockBook));
        when(bookRepository.save(any(Book.class))).thenReturn(mockBook);

        // When
        bookService.incrementStock(1, 5);

        // Then
        assertThat(mockBook.getStock()).isEqualTo(15);
    }

    @Test
    void givenNonExistingId_whenIncrementStock_thenThrow() {
        // Given
        when(bookRepository.findById(99)).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> bookService.incrementStock(99, 1))
                .isInstanceOf(BookException.BookNotFoundException.class);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // updateRating
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenValidId_whenUpdateRating_thenSetAndSync() {
        // Given
        when(bookRepository.findById(1)).thenReturn(Optional.of(mockBook));
        when(bookRepository.save(any(Book.class))).thenReturn(mockBook);

        // When
        bookService.updateRating(1, 4.8);

        // Then
        assertThat(mockBook.getRating()).isEqualTo(4.8);
    }

    @Test
    void givenNonExistingId_whenUpdateRating_thenThrow() {
        // Given
        when(bookRepository.findById(99)).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> bookService.updateRating(99, 5.0))
                .isInstanceOf(BookException.BookNotFoundException.class);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Read operations
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void whenGetAllBooks_thenDelegateToRepository() {
        // Given
        when(bookRepository.findByActiveTrue()).thenReturn(List.of(mockBook));

        // When
        List<Book> books = bookService.getAllBooks();

        // Then
        assertThat(books).hasSize(1);
        verify(bookRepository).findByActiveTrue();
    }

    @Test
    void givenExistingId_whenGetBookById_thenReturnPresent() {
        // Given
        when(bookRepository.findById(1)).thenReturn(Optional.of(mockBook));

        // When
        Optional<Book> result = bookService.getBookById(1);

        // Then
        assertThat(result).isPresent();
    }

    @Test
    void givenNonExistingId_whenGetBookById_thenReturnEmpty() {
        // Given
        when(bookRepository.findById(99)).thenReturn(Optional.empty());

        // When
        Optional<Book> result = bookService.getBookById(99);

        // Then
        assertThat(result).isEmpty();
    }

    @Test
    void whenGetBookByIsbn_thenDelegateToRepository() {
        // Given
        when(bookRepository.findByIsbn("1234567890")).thenReturn(Optional.of(mockBook));

        // When
        Optional<Book> result = bookService.getBookByIsbn("1234567890");

        // Then
        assertThat(result).isPresent();
    }

    @Test
    void whenGetByGenre_thenDelegateToRepository() {
        // Given
        when(bookRepository.findByGenreIgnoreCase("Fiction")).thenReturn(List.of(mockBook));

        // When & Then
        assertThat(bookService.getByGenre("Fiction")).hasSize(1);
    }

    @Test
    void whenGetByAuthor_thenDelegateToRepository() {
        // Given
        when(bookRepository.findByAuthorContainingIgnoreCase("Test")).thenReturn(List.of(mockBook));

        // When & Then
        assertThat(bookService.getByAuthor("Test")).hasSize(1);
    }

    @Test
    void whenGetByPriceRange_thenDelegateToRepository() {
        // Given
        when(bookRepository.findByPriceBetween(10.0, 50.0)).thenReturn(List.of(mockBook));

        // When & Then
        assertThat(bookService.getByPriceRange(10.0, 50.0)).hasSize(1);
    }

    @Test
    void whenGetFeaturedBooks_thenDelegateToRepository() {
        // Given
        when(bookRepository.findByFeaturedTrue()).thenReturn(List.of(mockBook));

        // When & Then
        assertThat(bookService.getFeaturedBooks()).hasSize(1);
    }

    @Test
    void whenGetNewArrivals_thenDelegateToRepository() {
        // Given
        when(bookRepository.findNewArrivals()).thenReturn(List.of(mockBook));

        // When & Then
        assertThat(bookService.getNewArrivals()).hasSize(1);
    }

    @Test
    void whenGetTopRated_thenDelegateToRepository() {
        // Given
        when(bookRepository.findTopRated()).thenReturn(List.of(mockBook));

        // When & Then
        assertThat(bookService.getTopRated()).hasSize(1);
    }

    @Test
    void whenGetInStockBooks_thenDelegateToRepository() {
        // Given
        when(bookRepository.findByStockGreaterThan(0)).thenReturn(List.of(mockBook));

        // When & Then
        assertThat(bookService.getInStockBooks()).hasSize(1);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // searchBooks (ES fallback logic)
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenEsReturnsResults_whenSearchBooks_thenUseThem() {
        // Given
        BookDocument doc = new BookDocument();
        doc.setId("1");
        when(bookSearchService.simpleKeywordSearch("clean")).thenReturn(List.of(doc));
        when(bookRepository.findAllById(anyList())).thenReturn(List.of(mockBook));

        // When
        List<Book> results = bookService.searchBooks("clean");

        // Then
        assertThat(results).hasSize(1);
        verify(bookSearchService).simpleKeywordSearch("clean");
        verify(bookRepository, never()).searchByKeyword(anyString());
    }

    @Test
    void givenEsReturnsEmpty_whenSearchBooks_thenFallbackToMySql() {
        // Given
        when(bookSearchService.simpleKeywordSearch("clean")).thenReturn(List.of());
        when(bookRepository.searchByKeyword("clean")).thenReturn(List.of(mockBook));

        // When
        List<Book> results = bookService.searchBooks("clean");

        // Then
        assertThat(results).hasSize(1);
        verify(bookRepository).searchByKeyword("clean");
    }

    @Test
    void givenEsThrows_whenSearchBooks_thenFallbackToMySql() {
        // Given
        when(bookSearchService.simpleKeywordSearch("clean")).thenThrow(new RuntimeException("ES Down"));
        when(bookRepository.searchByKeyword("clean")).thenReturn(List.of(mockBook));

        // When
        List<Book> results = bookService.searchBooks("clean");

        // Then
        assertThat(results).hasSize(1);
        verify(bookRepository).searchByKeyword("clean");
    }
}
