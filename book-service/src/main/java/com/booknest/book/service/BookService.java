package com.booknest.book.service;

import com.booknest.book.dto.request.CreateBookRequest;
import com.booknest.book.dto.request.UpdateBookRequest;
import com.booknest.book.entity.Book;

import java.util.List;
import java.util.Optional;

public interface BookService {

    Book addBook(CreateBookRequest request);

    List<Book> getAllBooks();

    Optional<Book> getBookById(int bookId);

    Optional<Book> getBookByIsbn(String isbn);

    List<Book> searchBooks(String keyword);

    List<Book> getByGenre(String genre);

    List<Book> getByAuthor(String author);

    List<Book> getByPriceRange(double min, double max);

    List<Book> getFeaturedBooks();

    List<Book> getNewArrivals();

    List<Book> getTopRated();

    List<Book> getInStockBooks();

    Book updateBook(int bookId, UpdateBookRequest request);

    void deleteBook(int bookId);

    void updateStock(int bookId, int newStock);

    void decrementStock(int bookId, int quantity);

    void incrementStock(int bookId, int quantity);

    void updateRating(int bookId, double newRating);
    
    List<Book> getRandomBooksByGenre(String genre, int count);
}
