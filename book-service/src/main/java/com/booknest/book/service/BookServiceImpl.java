package com.booknest.book.service;

import com.booknest.book.dto.request.CreateBookRequest;
import com.booknest.book.dto.request.UpdateBookRequest;
import com.booknest.book.entity.Book;
import com.booknest.book.exception.BookException;
import com.booknest.book.repository.BookRepository;
import com.booknest.book.search.BookDocument;
import com.booknest.book.search.BookSearchService;
import com.booknest.book.search.IndexSyncListener;
import org.springframework.data.domain.PageRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookServiceImpl implements BookService {

    public static final String BOOK_NOT_FOUND_MSG = "Book not found: ";
    public static final String DUPLICATE_ISBN_MSG = "Book with ISBN already exists: ";
    public static final String INSUFFICIENT_STOCK_MSG = "Insufficient stock for: ";

    private final BookRepository bookRepository;
    private final BookSearchService bookSearchService;
    private final IndexSyncListener indexSyncListener;

    @Override
    @Transactional
    public Book addBook(CreateBookRequest request) {
        if (request.getIsbn() != null && bookRepository.existsByIsbn(request.getIsbn())) {
            throw new BookException.DuplicateIsbnException(DUPLICATE_ISBN_MSG + request.getIsbn());
        }
        int randomDays = java.util.concurrent.ThreadLocalRandom.current().nextInt(2, 6);
        String randomDeliveryTime = randomDays + " Days";

        Book book = Book.builder()
            .title(request.getTitle()).author(request.getAuthor())
            .isbn(request.getIsbn()).genre(request.getGenre())
            .publisher(request.getPublisher()).price(request.getPrice())
            .stock(request.getStock()).description(request.getDescription())
            .coverImageUrl(request.getCoverImageUrl())
            .publishedDate(request.getPublishedDate())
            .featured(request.isFeatured())
            .numberOfPages(request.getNumberOfPages())
            .bindingType(request.getBindingType())
            .expectedDeliveryTime(randomDeliveryTime)
            .codAvailable(request.isCodAvailable()).build();

        Book saved = bookRepository.save(book);
        indexSyncListener.onBookSaved(saved);
        log.info("Book added: {} (id={})", saved.getTitle(), saved.getBookId());
        return saved;
    }

    @Override
    @Transactional
    public Book updateBook(int bookId, UpdateBookRequest request) {
        Book book = bookRepository.findById(bookId)
            .orElseThrow(() -> new BookException.BookNotFoundException(BOOK_NOT_FOUND_MSG + bookId));
        if (request.getTitle() != null)         book.setTitle(request.getTitle());
        if (request.getAuthor() != null)        book.setAuthor(request.getAuthor());
        if (request.getGenre() != null)         book.setGenre(request.getGenre());
        if (request.getPublisher() != null)     book.setPublisher(request.getPublisher());
        if (request.getPrice() != null)         book.setPrice(request.getPrice());
        if (request.getDescription() != null)   book.setDescription(request.getDescription());
        if (request.getCoverImageUrl() != null) book.setCoverImageUrl(request.getCoverImageUrl());
        if (request.getPublishedDate() != null) book.setPublishedDate(request.getPublishedDate());
        if (request.getIsbn() != null)          book.setIsbn(request.getIsbn());
        if (request.getStock() != null)         book.setStock(request.getStock());
        if (request.getFeatured() != null)      book.setFeatured(request.getFeatured());
        if (request.getActive() != null)        book.setActive(request.getActive());
        if (request.getNumberOfPages() != null) book.setNumberOfPages(request.getNumberOfPages());
        if (request.getBindingType() != null)   book.setBindingType(request.getBindingType());
        if (request.getCodAvailable() != null)  book.setCodAvailable(request.getCodAvailable());
        Book saved = bookRepository.save(book);
        indexSyncListener.onBookSaved(saved);
        return saved;
    }

    @Override
    @Transactional
    public void deleteBook(int bookId) {
        if (!bookRepository.existsById(bookId)) {
            throw new BookException.BookNotFoundException(BOOK_NOT_FOUND_MSG + bookId);
        }
        bookRepository.deleteById(bookId);
        indexSyncListener.onBookDeleted(bookId);
        log.info("Book deleted: {}", bookId);
    }

    @Override
    @Transactional
    public void updateStock(int bookId, int newStock) {
        Book book = bookRepository.findById(bookId)
            .orElseThrow(() -> new BookException.BookNotFoundException(BOOK_NOT_FOUND_MSG + bookId));
        book.setStock(newStock);
        indexSyncListener.onBookSaved(bookRepository.save(book));
    }

    @Override
    @Transactional
    public void decrementStock(int bookId, int quantity) {
        Book book = bookRepository.findById(bookId)
            .orElseThrow(() -> new BookException.BookNotFoundException(BOOK_NOT_FOUND_MSG + bookId));
        if (book.getStock() < quantity)
            throw new BookException.InsufficientStockException(INSUFFICIENT_STOCK_MSG + book.getTitle());
        book.setStock(book.getStock() - quantity);
        indexSyncListener.onBookSaved(bookRepository.save(book));
    }

    @Override
    @Transactional
    public void incrementStock(int bookId, int quantity) {
        Book book = bookRepository.findById(bookId)
            .orElseThrow(() -> new BookException.BookNotFoundException(BOOK_NOT_FOUND_MSG + bookId));
        book.setStock(book.getStock() + quantity);
        indexSyncListener.onBookSaved(bookRepository.save(book));
    }

    @Override
    @Transactional
    public void updateRating(int bookId, double newRating) {
        Book book = bookRepository.findById(bookId)
            .orElseThrow(() -> new BookException.BookNotFoundException(BOOK_NOT_FOUND_MSG + bookId));
        book.setRating(newRating);
        indexSyncListener.onBookSaved(bookRepository.save(book));
    }
    
    @Override
    public List<Book> getRandomBooksByGenre(String genre, int count) {
    	List<Book> books = bookRepository.findRandomByGenre(genre, PageRequest.of(0, count));
        if (books.size() < count) {
            throw new IllegalStateException(
                "Not enough '" + genre + "' books in stock to build a mystery box. " +
                "Need " + count + ", got " + books.size() + "."
            );
        }
        return books;
    }

    // ─── Read operations ─────────────────────────────────────────────────────

    @Override
    public List<Book> getAllBooks() { return bookRepository.findByActiveTrue(); }

    @Override
    public Optional<Book> getBookById(int bookId) { return bookRepository.findById(bookId); }

    @Override
    public Optional<Book> getBookByIsbn(String isbn) { return bookRepository.findByIsbn(isbn); }

    /**
     * Keyword search: tries Elasticsearch first, falls back to MySQL on failure.
     */
    @Override
    public List<Book> searchBooks(String keyword) {
        try {
            List<BookDocument> esDocs = bookSearchService.simpleKeywordSearch(keyword);
            if (!esDocs.isEmpty()) {
                List<Integer> ids = esDocs.stream()
                    .map(d -> Integer.parseInt(d.getId())).toList();
                return bookRepository.findAllById(ids);
            }
        } catch (Exception e) {
            log.warn("ES unavailable, falling back to MySQL search: {}", e.getMessage());
        }
        return bookRepository.searchByKeyword(keyword);
    }

    @Override public List<Book> getByGenre(String genre)          { return bookRepository.findByGenreIgnoreCase(genre); }
    @Override public List<Book> getByAuthor(String author)        { return bookRepository.findByAuthorContainingIgnoreCase(author); }
    @Override public List<Book> getByPriceRange(double min, double max) { return bookRepository.findByPriceBetween(min, max); }
    @Override public List<Book> getFeaturedBooks()                { return bookRepository.findByFeaturedTrue(); }
    @Override public List<Book> getNewArrivals()                  { return bookRepository.findNewArrivals(); }
    @Override public List<Book> getTopRated()                     { return bookRepository.findTopRated(); }
    @Override public List<Book> getInStockBooks()                 { return bookRepository.findByStockGreaterThan(0); }
}
