package com.booknest.book.search;

import com.booknest.book.entity.Book;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.assertj.core.api.Assertions.assertThat;

class BookDocumentTest {
    @Test
    void testLombokMethodsAndFrom() {
        LocalDate date = LocalDate.now();
        Book book = new Book();
        book.setBookId(1);
        book.setTitle("Title");
        book.setAuthor("Author");
        book.setIsbn("ISBN");
        book.setGenre("Genre");
        book.setPublisher("Publisher");
        book.setPrice(10.0);
        book.setStock(10);
        book.setRating(5.0);
        book.setDescription("Desc");
        book.setCoverImageUrl("url");
        book.setPublishedDate(date);
        book.setFeatured(true);
        book.setActive(true);
        
        BookDocument doc = BookDocument.from(book);
        
        assertThat(doc.getId()).isEqualTo("1");
        assertThat(doc.getTitle()).isEqualTo("Title");
        
        BookDocument doc2 = new BookDocument("1", "Title", "Author", "ISBN", "Genre", "Publisher", 
            10.0, 10, 5.0, "Desc", "url", date, true, true);
            
        BookDocument doc3 = new BookDocument();
        doc3.setId("1"); doc3.setTitle("Title"); doc3.setAuthor("Author"); doc3.setIsbn("ISBN");
        doc3.setGenre("Genre"); doc3.setPublisher("Publisher"); doc3.setPrice(10.0); doc3.setStock(10);
        doc3.setRating(5.0); doc3.setDescription("Desc"); doc3.setCoverImageUrl("url"); 
        doc3.setPublishedDate(date); doc3.setFeatured(true); doc3.setActive(true);
        
        assertThat(doc).isEqualTo(doc2).hasSameHashCodeAs(doc2);
        assertThat(doc2).isEqualTo(doc3);
        assertThat(doc.toString()).contains("Title");
    }
}
