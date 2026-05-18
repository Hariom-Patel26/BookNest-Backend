package com.booknest.cart.repository;

import com.booknest.cart.entity.CartItem;
import com.booknest.cart.entity.ItemType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CartItemRepository extends JpaRepository<CartItem, Integer> {
    Optional<CartItem> findByCartCartIdAndBookIdAndItemType(int cartId, int bookId, ItemType itemType);
    Optional<CartItem> findByCartCartIdAndBoxGenreAndItemType(int cartId, String boxGenre, ItemType itemType);
}
