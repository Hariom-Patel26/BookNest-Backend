package com.booknest.cart.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A line in the user's cart.
 *
 * Two flavours:
 *   - itemType = BOOK         → a normal book purchase (bookId, bookTitle, price set,
 *                               boxGenre / boxBookIds null/empty)
 *   - itemType = MYSTERY_BOX  → a "Mystery Box" purchase (bookId null,
 *                               bookTitle = e.g. "Fiction Mystery Box",
 *                               price = 899.00 hardcoded,
 *                               boxGenre = "Fiction",
 *                               boxBookIds = the 3 books inside)
 */
@Entity
@Table(name = "cart_items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int itemId;

    @Column(nullable = true)
    private Integer bookId;          // null for MYSTERY_BOX rows
    private String  bookTitle;       // for boxes: "Fiction Mystery Box"
    private Double  price;           // for boxes: 899.00
    private Integer quantity;

    // ─── Mystery-box fields ─────────────────────────────────────────

    /** BOOK (default) or MYSTERY_BOX. */
    @Enumerated(EnumType.STRING)
    @Column(name = "item_type", nullable = false, length = 20)
    @Builder.Default
    private ItemType itemType = ItemType.BOOK;

    /** Only set for MYSTERY_BOX rows — e.g. "Fiction", "Educational". */
    @Column(name = "box_genre")
    private String boxGenre;

    /**
     * The 3 (or N) book IDs that this mystery box contains.
     * Stored in side-table 'cart_item_box_books' (item_id, book_id).
     * Empty for normal BOOK rows.
     */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
        name = "cart_item_box_books",
        joinColumns = @JoinColumn(name = "item_id")
    )
    @Column(name = "book_id")
    @Builder.Default
    private List<Integer> boxBookIds = new ArrayList<>();

    // ─── Existing parent relation ───────────────────────────────────
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cart_id")
    private Cart cart;
}
