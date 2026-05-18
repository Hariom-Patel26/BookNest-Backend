package com.booknest.book.search;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.annotations.Query;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data Elasticsearch repository for BookDocument.
 *
 * Provides:
 *  - Derived query methods (findBy*)
 *  - @Query with native Elasticsearch JSON queries
 *  - Full multi-field search via ElasticsearchOperations (in BookSearchService)
 */
@Repository
public interface BookSearchRepository extends ElasticsearchRepository<BookDocument, String> {

    // Simple field queries
    List<BookDocument> findByGenre(String genre);

    List<BookDocument> findByFeaturedTrue();

    List<BookDocument> findByActiveTrue();

    List<BookDocument> findByStockGreaterThan(int stock);

    Page<BookDocument> findByActiveTrue(Pageable pageable);

    // Range query
    List<BookDocument> findByPriceBetween(double min, double max);

    // Rating filter
    List<BookDocument> findByRatingGreaterThanEqual(double minRating);

    // Combined genre + stock
    List<BookDocument> findByGenreAndStockGreaterThan(String genre, int stock);

    /**
     * Multi-field full-text search across title, author, genre, description.
     * Uses Elasticsearch multi_match query with fuzziness for typo tolerance.
     */
    @Query("""
        {
          "bool": {
            "should": [
              {
                "multi_match": {
                  "query": "?0",
                  "fields": ["title^3", "author^2", "description", "publisher"],
                  "type": "best_fields",
                  "fuzziness": "AUTO",
                  "operator": "or"
                }
              },
              {
                "multi_match": {
                  "query": "?0",
                  "fields": ["genre", "isbn"],
                  "type": "best_fields",
                  "operator": "or"
                }
              }
            ]
          }
        }
        """)
    List<BookDocument> searchByKeyword(String keyword);

    /**
     * Search only in active + in-stock books.
     */
    @Query("""
        {
          "bool": {
            "must": {
              "bool": {
                "should": [
                  {
                    "multi_match": {
                      "query": "?0",
                      "fields": ["title^3", "author^2", "description"],
                      "fuzziness": "AUTO"
                    }
                  },
                  {
                    "multi_match": {
                      "query": "?0",
                      "fields": ["genre"]
                    }
                  }
                ]
              }
            },
            "filter": [
              { "term": { "active": true } },
              { "range": { "stock": { "gt": 0 } } }
            ]
          }
        }
        """)
    List<BookDocument> searchAvailable(String keyword);
}
