package com.booknest.book.search;

import com.booknest.book.entity.Book;
import com.booknest.book.repository.BookRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class IndexSyncListenerTest {

    private BookSearchService bookSearchService;
    private BookRepository bookRepository;
    private IndexSyncListener listener;

    @BeforeEach
    void setUp() {
        bookSearchService = mock(BookSearchService.class);
        bookRepository = mock(BookRepository.class);
        listener = new IndexSyncListener(bookSearchService, bookRepository);
    }

    @Test
    void reindexOnStartup_success() {
        Book b = new Book();
        b.setBookId(1);
        when(bookRepository.findAll()).thenReturn(List.of(b));
        listener.reindexOnStartup();
        verify(bookSearchService).reindexAll(anyList());
    }

    @Test
    void reindexOnStartup_exception() {
        when(bookRepository.findAll()).thenThrow(new RuntimeException("DB Error"));
        listener.reindexOnStartup();
        verify(bookSearchService, never()).reindexAll(anyList());
    }

    @Test
    void onBookSaved_success() {
        Book b = new Book();
        b.setBookId(1);
        listener.onBookSaved(b);
        verify(bookSearchService).indexBook(any());
    }

    @Test
    void onBookSaved_exception() {
        doThrow(new RuntimeException("ES Error")).when(bookSearchService).indexBook(any());
        Book b = new Book();
        b.setBookId(1);
        org.assertj.core.api.Assertions.assertThatCode(() -> listener.onBookSaved(b)).doesNotThrowAnyException();
    }

    @Test
    void onBookDeleted_success() {
        listener.onBookDeleted(1);
        verify(bookSearchService).deleteFromIndex("1");
    }

    @Test
    void onBookDeleted_exception() {
        doThrow(new RuntimeException("ES Error")).when(bookSearchService).deleteFromIndex(anyString());
        org.assertj.core.api.Assertions.assertThatCode(() -> listener.onBookDeleted(1)).doesNotThrowAnyException();
    }
}
