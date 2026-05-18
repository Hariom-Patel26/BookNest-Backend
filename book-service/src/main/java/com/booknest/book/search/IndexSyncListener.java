package com.booknest.book.search;

import com.booknest.book.entity.Book;
import com.booknest.book.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Keeps the Elasticsearch index in sync with the MySQL books table.
 *
 * Strategy:
 *  1. On startup → bulk reindex all books from MySQL into ES
 *  2. On book create/update → index single document
 *  3. On book delete → remove single document
 *
 * The sync is fire-and-forget (@Async) so it never blocks
 * the main HTTP thread or database transaction.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class IndexSyncListener {

    private final BookSearchService bookSearchService;
    private final BookRepository bookRepository;

    /**
     * Full reindex on startup. Runs asynchronously after the
     * application context is fully initialised.
     */
    @EventListener(ApplicationReadyEvent.class)
    @Async
    public void reindexOnStartup() {
        log.info("Starting Elasticsearch full reindex from MySQL...");
        try {
            List<Book> allBooks = bookRepository.findAll();
            List<BookDocument> docs = allBooks.stream()
                .map(BookDocument::from)
                .toList();
            bookSearchService.reindexAll(docs);
            log.info("Reindex complete: {} books indexed into Elasticsearch", docs.size());
        } catch (Exception e) {
            log.error("Elasticsearch reindex failed: {}. Falling back to MySQL search.", e.getMessage());
        }
    }

    /**
     * Index or update a single book document.
     * Call this after any book create/update operation.
     */
    public void onBookSaved(Book book) {
        try {
            bookSearchService.indexBook(BookDocument.from(book));
            log.debug("Book synced to ES: id={}", book.getBookId());
        } catch (Exception e) {
            log.warn("Failed to sync book {} to ES: {}", book.getBookId(), e.getMessage());
        }
    }

    /**
     * Remove a book from the ES index.
     * Call this after a book delete operation.
     */
    public void onBookDeleted(int bookId) {
        try {
            bookSearchService.deleteFromIndex(String.valueOf(bookId));
            log.debug("Book removed from ES index: id={}", bookId);
        } catch (Exception e) {
            log.warn("Failed to remove book {} from ES: {}", bookId, e.getMessage());
        }
    }
}
