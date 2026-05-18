package com.booknest.book;

import com.booknest.book.dto.request.CreateBookRequest;
import com.booknest.book.dto.request.UpdateBookRequest;
import com.booknest.book.entity.Book;
import com.booknest.book.exception.BookException;
import com.booknest.book.repository.BookRepository;
import com.booknest.book.search.BookDocument;
import com.booknest.book.search.BookSearchService;
import com.booknest.book.search.IndexSyncListener;
import com.booknest.book.service.BookServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock BookRepository bookRepository;
    @Mock BookSearchService bookSearchService;
    @Mock IndexSyncListener indexSyncListener;
    @InjectMocks BookServiceImpl bookService;

    private Book mockBook;

    @BeforeEach
    void setUp() {
        mockBook = Book.builder()
            .bookId(1).title("Clean Code").author("Robert Martin")
            .isbn("978-0132350884").genre("Programming").price(49.99).stock(10)
            .active(true).featured(false).rating(4.5).build();
    }

    // ─── Add Book ────────────────────────────────────────────────────

    @Test
    void addBook_success() {
        CreateBookRequest req = CreateBookRequest.builder()
            .title("Clean Code").author("Robert Martin").isbn("978-0132350884")
            .genre("Programming").price(49.99).stock(10).build();
        when(bookRepository.existsByIsbn(req.getIsbn())).thenReturn(false);
        when(bookRepository.save(any())).thenReturn(mockBook);
        Book result = bookService.addBook(req);
        assertThat(result.getTitle()).isEqualTo("Clean Code");
        verify(indexSyncListener).onBookSaved(mockBook);
    }

    @Test
    void addBook_nullIsbn_success() {
        CreateBookRequest req = CreateBookRequest.builder()
            .title("No ISBN Book").author("Author").price(10).stock(1).build();
        when(bookRepository.save(any())).thenReturn(mockBook);
        Book result = bookService.addBook(req);
        assertThat(result).isNotNull();
    }

    @Test
    void addBook_duplicateIsbn_throws() {
        CreateBookRequest req = CreateBookRequest.builder()
            .title("X").author("Y").isbn("978-0132350884").price(10).stock(1).build();
        when(bookRepository.existsByIsbn(req.getIsbn())).thenReturn(true);
        assertThatThrownBy(() -> bookService.addBook(req))
            .isInstanceOf(BookException.DuplicateIsbnException.class);
    }

    // ─── Update Book ─────────────────────────────────────────────────

    @Test
    void updateBook_partialUpdate_success() {
        UpdateBookRequest req = UpdateBookRequest.builder().title("Only Title").build();
        when(bookRepository.findById(1)).thenReturn(Optional.of(mockBook));
        when(bookRepository.save(any())).thenReturn(mockBook);

        bookService.updateBook(1, req);
        assertThat(mockBook.getTitle()).isEqualTo("Only Title");
        assertThat(mockBook.getAuthor()).isEqualTo("Robert Martin"); // unchanged
    }

    @Test
    void updateBook_notFound_throws() {
        when(bookRepository.findById(99)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> bookService.updateBook(99, UpdateBookRequest.builder().build()))
            .isInstanceOf(BookException.BookNotFoundException.class);
    }

    // ─── Delete Book ─────────────────────────────────────────────────

    @Test
    void deleteBook_success() {
        when(bookRepository.existsById(1)).thenReturn(true);
        bookService.deleteBook(1);
        verify(bookRepository).deleteById(1);
        verify(indexSyncListener).onBookDeleted(1);
    }

    @Test
    void deleteBook_notFound_throws() {
        when(bookRepository.existsById(99)).thenReturn(false);
        assertThatThrownBy(() -> bookService.deleteBook(99))
            .isInstanceOf(BookException.BookNotFoundException.class);
    }

    // ─── Stock Management ────────────────────────────────────────────

    @Test
    void updateStock_success() {
        when(bookRepository.findById(1)).thenReturn(Optional.of(mockBook));
        when(bookRepository.save(any())).thenReturn(mockBook);
        bookService.updateStock(1, 25);
        assertThat(mockBook.getStock()).isEqualTo(25);
    }

    @Test
    void updateStock_notFound_throws() {
        when(bookRepository.findById(99)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> bookService.updateStock(99, 10))
            .isInstanceOf(BookException.BookNotFoundException.class);
    }

    @Test
    void decrementStock_success() {
        when(bookRepository.findById(1)).thenReturn(Optional.of(mockBook));
        when(bookRepository.save(any())).thenReturn(mockBook);
        bookService.decrementStock(1, 3);
        assertThat(mockBook.getStock()).isEqualTo(7);
    }

    @Test
    void decrementStock_insufficientStock_throws() {
        mockBook.setStock(2);
        when(bookRepository.findById(1)).thenReturn(Optional.of(mockBook));
        assertThatThrownBy(() -> bookService.decrementStock(1, 5))
            .isInstanceOf(BookException.InsufficientStockException.class);
    }

    @Test
    void incrementStock_success() {
        when(bookRepository.findById(1)).thenReturn(Optional.of(mockBook));
        when(bookRepository.save(any())).thenReturn(mockBook);
        bookService.incrementStock(1, 5);
        assertThat(mockBook.getStock()).isEqualTo(15);
    }

    @Test
    void incrementStock_notFound_throws() {
        when(bookRepository.findById(99)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> bookService.incrementStock(99, 5))
            .isInstanceOf(BookException.BookNotFoundException.class);
    }

    // ─── Update Rating ───────────────────────────────────────────────

    @Test
    void updateRating_success() {
        when(bookRepository.findById(1)).thenReturn(Optional.of(mockBook));
        when(bookRepository.save(any())).thenReturn(mockBook);
        bookService.updateRating(1, 4.8);
        assertThat(mockBook.getRating()).isEqualTo(4.8);
    }

    @Test
    void updateRating_notFound_throws() {
        when(bookRepository.findById(99)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> bookService.updateRating(99, 4.0))
            .isInstanceOf(BookException.BookNotFoundException.class);
    }

    // ─── Read Operations ─────────────────────────────────────────────

    @Test
    void getAllBooks_returnsActiveBooks() {
        when(bookRepository.findByActiveTrue()).thenReturn(List.of(mockBook));
        List<Book> results = bookService.getAllBooks();
        assertThat(results).hasSize(1);
    }

    @Test
    void getBookById_found() {
        when(bookRepository.findById(1)).thenReturn(Optional.of(mockBook));
        Optional<Book> result = bookService.getBookById(1);
        assertThat(result).isPresent();
        assertThat(result.get().getTitle()).isEqualTo("Clean Code");
    }

    @Test
    void getBookById_notFound() {
        when(bookRepository.findById(99)).thenReturn(Optional.empty());
        assertThat(bookService.getBookById(99)).isEmpty();
    }

    @Test
    void getBookByIsbn_found() {
        when(bookRepository.findByIsbn("978-0132350884")).thenReturn(Optional.of(mockBook));
        Optional<Book> result = bookService.getBookByIsbn("978-0132350884");
        assertThat(result).isPresent();
    }

    @Test
    void getBookByIsbn_notFound() {
        when(bookRepository.findByIsbn("000")).thenReturn(Optional.empty());
        assertThat(bookService.getBookByIsbn("000")).isEmpty();
    }

    // ─── Search with ES fallback ─────────────────────────────────────

    @Test
    void searchBooks_esReturnsResults() {
        BookDocument doc = BookDocument.builder().id("1").title("Clean Code").build();
        when(bookSearchService.simpleKeywordSearch("code")).thenReturn(List.of(doc));
        when(bookRepository.findAllById(List.of(1))).thenReturn(List.of(mockBook));

        List<Book> results = bookService.searchBooks("code");
        assertThat(results).hasSize(1);
        verify(bookRepository, never()).searchByKeyword(any());
    }

    @Test
    void searchBooks_esReturnsEmpty_fallsBackToMySQL() {
        when(bookSearchService.simpleKeywordSearch("code")).thenReturn(List.of());
        when(bookRepository.searchByKeyword("code")).thenReturn(List.of(mockBook));

        List<Book> results = bookService.searchBooks("code");
        assertThat(results).hasSize(1);
    }

    @Test
    void searchBooks_esUnavailable_fallsBackToMySQL() {
        when(bookSearchService.simpleKeywordSearch("code")).thenThrow(new RuntimeException("ES down"));
        when(bookRepository.searchByKeyword("code")).thenReturn(List.of(mockBook));

        List<Book> results = bookService.searchBooks("code");
        assertThat(results).hasSize(1);
    }

    // ─── Filter Operations ───────────────────────────────────────────

    @Test
    void getByGenre_returnsList() {
        when(bookRepository.findByGenreIgnoreCase("Programming")).thenReturn(List.of(mockBook));
        assertThat(bookService.getByGenre("Programming")).hasSize(1);
    }

    @Test
    void getByAuthor_returnsList() {
        when(bookRepository.findByAuthorContainingIgnoreCase("Martin")).thenReturn(List.of(mockBook));
        assertThat(bookService.getByAuthor("Martin")).hasSize(1);
    }

    @Test
    void getByPriceRange_returnsList() {
        when(bookRepository.findByPriceBetween(30.0, 60.0)).thenReturn(List.of(mockBook));
        assertThat(bookService.getByPriceRange(30.0, 60.0)).hasSize(1);
    }

    @Test
    void getFeaturedBooks_returnsList() {
        when(bookRepository.findByFeaturedTrue()).thenReturn(List.of(mockBook));
        assertThat(bookService.getFeaturedBooks()).hasSize(1);
    }

    @Test
    void getNewArrivals_returnsList() {
        when(bookRepository.findNewArrivals()).thenReturn(List.of(mockBook));
        assertThat(bookService.getNewArrivals()).hasSize(1);
    }

    @Test
    void getTopRated_returnsList() {
        when(bookRepository.findTopRated()).thenReturn(List.of(mockBook));
        assertThat(bookService.getTopRated()).hasSize(1);
    }

    @Test
    void getInStockBooks_returnsList() {
        when(bookRepository.findByStockGreaterThan(0)).thenReturn(List.of(mockBook));
        assertThat(bookService.getInStockBooks()).hasSize(1);
    }
}
