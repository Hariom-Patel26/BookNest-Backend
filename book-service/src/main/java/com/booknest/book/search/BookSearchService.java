package com.booknest.book.search;

import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.TextQueryType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Advanced search service using ElasticsearchOperations for
 * programmatic query building beyond what the repository supports.
 *
 * Supports:
 *  - Multi-field fuzzy search
 *  - Filtered searches (genre + price + rating + stock)
 *  - Prefix / autocomplete search
 *  - Top-rated books
 *  - Paginated catalog
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BookSearchService {

    // ─── SonarQube Fix: Constants for repeated ES field name strings ─────────
    public static final String FIELD_RATING = "rating";
    public static final String FIELD_GENRE = "genre";
    public static final String FIELD_ACTIVE = "active";

    private final ElasticsearchOperations elasticsearchOperations;
    private final BookSearchRepository bookSearchRepository;

    // ─── Index a single book ─────────────────────────────────────────────────

    public BookDocument indexBook(BookDocument doc) {
        BookDocument saved = bookSearchRepository.save(doc);
        log.info("Book indexed in ES: id={}, title={}", saved.getId(), saved.getTitle());
        return saved;
    }

    public void deleteFromIndex(String bookId) {
        bookSearchRepository.deleteById(bookId);
        log.info("Book removed from ES index: id={}", bookId);
    }

    public void updateIndex(BookDocument doc) {
        bookSearchRepository.save(doc);
    }

    // ─── Simple repository-based searches ────────────────────────────────────

    public List<BookDocument> simpleKeywordSearch(String keyword) {
        return bookSearchRepository.searchByKeyword(keyword);
    }

    public List<BookDocument> searchAvailable(String keyword) {
        return bookSearchRepository.searchAvailable(keyword);
    }

    public List<BookDocument> findByGenre(String genre) {
        return bookSearchRepository.findByGenre(genre);
    }

    public List<BookDocument> findFeatured() {
        return bookSearchRepository.findByFeaturedTrue();
    }

    public List<BookDocument> findByPriceRange(double min, double max) {
        return bookSearchRepository.findByPriceBetween(min, max);
    }

    public List<BookDocument> findTopRated(double minRating) {
        return bookSearchRepository.findByRatingGreaterThanEqual(minRating);
    }

    public List<BookDocument> findInStock() {
        return bookSearchRepository.findByStockGreaterThan(0);
    }

    // ─── Advanced: multi-field fuzzy search with filters ─────────────────────

    /**
     * Full advanced search: keyword + optional genre + optional price range.
     * Built programmatically so filters can be combined dynamically.
     */
    public List<BookDocument> advancedSearch(String keyword, String genre,
                                               Double minPrice, Double maxPrice,
                                               Double minRating) {
        var boolQuery = new BoolQuery.Builder();

        applyKeywordQuery(boolQuery, keyword);
        applyActiveFilter(boolQuery);
        applyGenreFilter(boolQuery, genre);
        applyPriceRangeFilter(boolQuery, minPrice, maxPrice);
        applyRatingFilter(boolQuery, minRating);

        NativeQuery nativeQuery = NativeQuery.builder()
            .withQuery(Query.of(q -> q.bool(boolQuery.build())))
            .withPageable(PageRequest.of(0, 100))
            .withSort(Sort.by(Sort.Direction.DESC, FIELD_RATING))
            .build();

        SearchHits<BookDocument> hits = elasticsearchOperations.search(
            nativeQuery, BookDocument.class);

        List<BookDocument> results = hits.getSearchHits().stream()
            .map(SearchHit::getContent)
            .toList();

        log.info("Advanced search '{}': {} results", keyword, results.size());
        return results;
    }

    private void applyKeywordQuery(BoolQuery.Builder boolQuery, String keyword) {
        if (keyword != null && !keyword.isBlank()) {
            boolQuery.must(Query.of(q -> q.multiMatch(mm -> mm
                .query(keyword)
                .fields("title^3", "author^2", FIELD_GENRE, "description", "isbn", "publisher")
                .fuzziness("AUTO")
                .type(TextQueryType.BestFields)
            )));
        } else {
            boolQuery.must(Query.of(q -> q.matchAll(m -> m)));
        }
    }

    private void applyActiveFilter(BoolQuery.Builder boolQuery) {
        boolQuery.filter(Query.of(q -> q.term(t -> t.field(FIELD_ACTIVE).value(true))));
    }

    private void applyGenreFilter(BoolQuery.Builder boolQuery, String genre) {
        if (genre != null && !genre.isBlank()) {
            boolQuery.filter(Query.of(q -> q.term(t -> t.field(FIELD_GENRE).value(genre))));
        }
    }

    private void applyPriceRangeFilter(BoolQuery.Builder boolQuery, Double minPrice, Double maxPrice) {
        if (minPrice != null || maxPrice != null) {
            boolQuery.filter(Query.of(q -> q.range(r -> {
                r.field("price");
                if (minPrice != null) r.gte(co.elastic.clients.json.JsonData.of(minPrice));
                if (maxPrice != null) r.lte(co.elastic.clients.json.JsonData.of(maxPrice));
                return r;
            })));
        }
    }

    private void applyRatingFilter(BoolQuery.Builder boolQuery, Double minRating) {
        if (minRating != null) {
            boolQuery.filter(Query.of(q -> q.range(r ->
                r.field(FIELD_RATING).gte(co.elastic.clients.json.JsonData.of(minRating))
            )));
        }
    }

    /**
     * Autocomplete / prefix search for the search bar.
     * Matches prefix on title and author fields.
     */
    public List<BookDocument> autocomplete(String prefix) {
        var prefixQuery = new BoolQuery.Builder()
            .should(Query.of(q -> q.prefix(p -> p.field("title").value(prefix.toLowerCase()))))
            .should(Query.of(q -> q.prefix(p -> p.field("author").value(prefix.toLowerCase()))))
            .minimumShouldMatch("1");

        NativeQuery nativeQuery = NativeQuery.builder()
            .withQuery(Query.of(q -> q.bool(prefixQuery.build())))
            .withPageable(PageRequest.of(0, 10))
            .build();

        return elasticsearchOperations.search(nativeQuery, BookDocument.class)
            .getSearchHits().stream()
            .map(SearchHit::getContent)
            .toList();
    }

    /**
     * Find similar books by genre and price proximity.
     */
    public List<BookDocument> findSimilar(String genre, double price, String excludeId) {
        var boolQuery = new BoolQuery.Builder()
            .must(Query.of(q -> q.term(t -> t.field(FIELD_GENRE).value(genre))))
            .filter(Query.of(q -> q.range(r -> r
                .field("price")
                .gte(co.elastic.clients.json.JsonData.of(price * 0.7))
                .lte(co.elastic.clients.json.JsonData.of(price * 1.3))
            )))
            .filter(Query.of(q -> q.term(t -> t.field(FIELD_ACTIVE).value(true))))
            .mustNot(Query.of(q -> q.ids(i -> i.values(excludeId))));

        NativeQuery nativeQuery = NativeQuery.builder()
            .withQuery(Query.of(q -> q.bool(boolQuery.build())))
            .withPageable(PageRequest.of(0, 6))
            .withSort(Sort.by(Sort.Direction.DESC, FIELD_RATING))
            .build();

        return elasticsearchOperations.search(nativeQuery, BookDocument.class)
            .getSearchHits().stream()
            .map(SearchHit::getContent)
            .toList();
    }

    /**
     * Get top N books sorted by rating descending.
     */
    public List<BookDocument> getTopRated(int size) {
        NativeQuery nativeQuery = NativeQuery.builder()
            .withQuery(Query.of(q -> q.term(t -> t.field(FIELD_ACTIVE).value(true))))
            .withPageable(PageRequest.of(0, size, Sort.by(Sort.Direction.DESC, FIELD_RATING)))
            .build();

        return elasticsearchOperations.search(nativeQuery, BookDocument.class)
            .getSearchHits().stream()
            .map(SearchHit::getContent)
            .toList();
    }

    /**
     * Bulk reindex all books into Elasticsearch.
     * Called on startup or when rebuilding the index.
     */
    public void reindexAll(List<BookDocument> documents) {
        var indexOps = elasticsearchOperations.indexOps(BookDocument.class);
        if (indexOps.exists()) {
            bookSearchRepository.deleteAll();
        } else {
            // Create index and apply mappings if it doesn't exist
            indexOps.create();
            indexOps.putMapping();
        }
        bookSearchRepository.saveAll(documents);
        log.info("Bulk reindex complete: {} books indexed", documents.size());
    }
}
