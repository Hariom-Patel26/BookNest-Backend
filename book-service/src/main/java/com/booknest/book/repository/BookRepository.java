package com.booknest.book.repository;

import com.booknest.book.entity.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BookRepository extends JpaRepository<Book, Integer> {

	List<Book> findByTitleContainingIgnoreCase(String title);

	List<Book> findByAuthorContainingIgnoreCase(String author);

	Optional<Book> findByIsbn(String isbn);

	List<Book> findByGenreIgnoreCase(String genre);

	List<Book> findByPriceBetween(double minPrice, double maxPrice);

	List<Book> findByStockGreaterThan(int stock);

	List<Book> findByFeaturedTrue();

	List<Book> findByActiveTrue();

	@Query("SELECT b FROM Book b WHERE " + "LOWER(b.title) LIKE LOWER(CONCAT('%', CONCAT(:keyword, '%'))) OR "
			+ "LOWER(b.author) LIKE LOWER(CONCAT('%', CONCAT(:keyword, '%'))) OR "
			+ "LOWER(b.genre) LIKE LOWER(CONCAT('%', CONCAT(:keyword, '%'))) OR "
			+ "LOWER(b.isbn) LIKE LOWER(CONCAT('%', CONCAT(:keyword, '%'))) OR "
			+ "LOWER(b.publisher) LIKE LOWER(CONCAT('%', CONCAT(:keyword, '%')))")
	List<Book> searchByKeyword(@Param("keyword") String keyword);

	@Query("SELECT b FROM Book b ORDER BY b.rating DESC")
	List<Book> findTopRated();

	@Query("SELECT b FROM Book b ORDER BY b.bookId DESC")
	List<Book> findNewArrivals();

	boolean existsByIsbn(String isbn);

	@Query(value = """
			SELECT * FROM books
			WHERE (LOWER(genre) = LOWER(:genre) OR LOWER(:genre) = 'mixed')
			  AND active = true
			  AND stock > 0
			ORDER BY RAND()
			""", nativeQuery = true)
	List<Book> findRandomByGenre(@Param("genre") String genre, Pageable pageable);
}
