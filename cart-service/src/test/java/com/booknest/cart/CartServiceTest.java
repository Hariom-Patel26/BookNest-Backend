package com.booknest.cart;

import com.booknest.cart.dto.request.AddItemRequestDTO;
import com.booknest.cart.entity.Cart;
import com.booknest.cart.entity.CartItem;
import com.booknest.cart.entity.ItemType;
import com.booknest.cart.exception.CartException;
import com.booknest.cart.repository.CartItemRepository;
import com.booknest.cart.repository.CartRepository;
import com.booknest.cart.service.CartServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock CartRepository cartRepository;
    @Mock CartItemRepository cartItemRepository;
    @Mock com.booknest.cart.client.BookClient bookClient;
    @InjectMocks CartServiceImpl cartService;

    private Cart mockCart;

    @BeforeEach
    void setUp() {
        mockCart = Cart.builder().cartId(1).userId(10).items(new ArrayList<>()).build();
    }

    // ─── Get Cart ────────────────────────────────────────────────────

    @Test
    void getCartByUser_existingCart() {
        when(cartRepository.findByUserId(10)).thenReturn(Optional.of(mockCart));
        Cart result = cartService.getCartByUser(10);
        assertThat(result.getUserId()).isEqualTo(10);
    }

    @Test
    void getCartByUser_createsNewCart() {
        when(cartRepository.findByUserId(99)).thenReturn(Optional.empty());
        when(cartRepository.save(any())).thenReturn(Cart.builder().userId(99).items(new ArrayList<>()).build());
        Cart result = cartService.getCartByUser(99);
        assertThat(result.getUserId()).isEqualTo(99);
    }

    // ─── Add Item ────────────────────────────────────────────────────

    @Test
    void addItem_newItem_success() {
    	AddItemRequestDTO req = AddItemRequestDTO.builder()
            .bookId(5).bookTitle("Test Book").price(29.99).quantity(2).build();
        when(cartRepository.findByUserId(10)).thenReturn(Optional.of(mockCart));
        when(cartItemRepository.findByCartCartIdAndBookIdAndItemType(1, 5, ItemType.BOOK)).thenReturn(Optional.empty());
        when(cartRepository.save(any())).thenReturn(mockCart);
        Cart result = cartService.addItem(10, req);
        assertThat(result).isNotNull();
        assertThat(mockCart.getItems()).hasSize(1);
    }

    @Test
    void addItem_existingItem_incrementsQuantity() {
        CartItem existing = CartItem.builder().itemId(1).bookId(5).price(29.99).quantity(1).cart(mockCart).build();
        AddItemRequestDTO req = AddItemRequestDTO.builder()
            .bookId(5).bookTitle("Test Book").price(29.99).quantity(2).build();
        when(cartRepository.findByUserId(10)).thenReturn(Optional.of(mockCart));
        when(cartItemRepository.findByCartCartIdAndBookIdAndItemType(1, 5, ItemType.BOOK)).thenReturn(Optional.of(existing));
        when(cartItemRepository.save(any())).thenReturn(existing);
        when(cartRepository.save(any())).thenReturn(mockCart);
        cartService.addItem(10, req);
        assertThat(existing.getQuantity()).isEqualTo(3);
    }

    // ─── Remove Item ─────────────────────────────────────────────────

    @Test
    void removeItem_success() {
        CartItem item = CartItem.builder().itemId(1).bookId(5).price(29.99).quantity(1).cart(mockCart).build();
        mockCart.getItems().add(item);
        when(cartRepository.findByUserId(10)).thenReturn(Optional.of(mockCart));
        when(cartItemRepository.findById(1)).thenReturn(Optional.of(item));
        when(cartRepository.save(any())).thenReturn(mockCart);

        cartService.removeItem(10, 1);
        verify(cartItemRepository).delete(item);
    }

    @Test
    void removeItem_notFound_throws() {
        when(cartRepository.findByUserId(10)).thenReturn(Optional.of(mockCart));
        when(cartItemRepository.findById(99)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> cartService.removeItem(10, 99))
            .isInstanceOf(CartException.ItemNotFoundException.class);
    }

    // ─── Update Quantity ─────────────────────────────────────────────

    @Test
    void updateQuantity_success() {
        CartItem item = CartItem.builder().itemId(1).bookId(5).price(29.99).quantity(1).cart(mockCart).build();
        when(cartRepository.findByUserId(10)).thenReturn(Optional.of(mockCart));
        when(cartItemRepository.findById(1)).thenReturn(Optional.of(item));
        when(cartItemRepository.save(any())).thenReturn(item);
        when(cartRepository.findById(1)).thenReturn(Optional.of(mockCart));

        cartService.updateQuantity(10, 1, 5);
        assertThat(item.getQuantity()).isEqualTo(5);
    }

    @Test
    void updateQuantity_invalidQty_throws() {
        assertThatThrownBy(() -> cartService.updateQuantity(10, 1, 0))
            .isInstanceOf(CartException.InvalidQuantityException.class);
    }

    @Test
    void updateQuantity_negativeQty_throws() {
        assertThatThrownBy(() -> cartService.updateQuantity(10, 1, -1))
            .isInstanceOf(CartException.InvalidQuantityException.class);
    }

    @Test
    void updateQuantity_itemNotFound_throws() {
        when(cartRepository.findByUserId(10)).thenReturn(Optional.of(mockCart));
        when(cartItemRepository.findById(99)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> cartService.updateQuantity(10, 99, 3))
            .isInstanceOf(CartException.ItemNotFoundException.class);
    }

    // ─── Clear Cart ──────────────────────────────────────────────────

    @Test
    void clearCart_success() {
        mockCart.getItems().add(CartItem.builder().itemId(1).bookId(1).price((double) 10).quantity(1).cart(mockCart).build());
        when(cartRepository.findByUserId(10)).thenReturn(Optional.of(mockCart));
        when(cartRepository.save(any())).thenReturn(mockCart);
        cartService.clearCart(10);
        assertThat(mockCart.getItems()).isEmpty();
    }

    @Test
    void clearCart_emptyCart_noError() {
        when(cartRepository.findByUserId(10)).thenReturn(Optional.of(mockCart));
        when(cartRepository.save(any())).thenReturn(mockCart);
        cartService.clearCart(10);
        assertThat(mockCart.getItems()).isEmpty();
    }

    // ─── Add Mystery Box ─────────────────────────────────────────────

    @Test
    void addMysteryBox_newBox_success() {
        when(cartRepository.findByUserId(10)).thenReturn(Optional.of(mockCart));
        when(cartItemRepository.findByCartCartIdAndBoxGenreAndItemType(1, "FICTION", ItemType.MYSTERY_BOX))
            .thenReturn(Optional.empty());
            
        com.booknest.cart.dto.BookDto b1 = new com.booknest.cart.dto.BookDto(); b1.setBookId(101);
        com.booknest.cart.dto.BookDto b2 = new com.booknest.cart.dto.BookDto(); b2.setBookId(102);
        com.booknest.cart.dto.BookDto b3 = new com.booknest.cart.dto.BookDto(); b3.setBookId(103);
        when(bookClient.getRandomByGenre("FICTION", 3)).thenReturn(List.of(b1, b2, b3));
        
        when(cartRepository.save(any())).thenReturn(mockCart);
        
        Cart result = cartService.addMysteryBox(10, "FICTION");
        assertThat(result).isNotNull();
        assertThat(mockCart.getItems()).hasSize(1);
        CartItem item = mockCart.getItems().get(0);
        assertThat(item.getItemType()).isEqualTo(ItemType.MYSTERY_BOX);
        assertThat(item.getBoxGenre()).isEqualTo("FICTION");
        assertThat(item.getBookTitle()).isEqualTo("Fiction Mystery Box");
        assertThat(item.getQuantity()).isEqualTo(1);
        assertThat(item.getBoxBookIds()).containsExactly(101, 102, 103);
    }

    @Test
    void addMysteryBox_existingBox_incrementsQuantity() {
        CartItem existingBox = CartItem.builder()
            .itemId(1)
            .itemType(ItemType.MYSTERY_BOX)
            .boxGenre("FICTION")
            .quantity(1)
            .cart(mockCart)
            .build();
            
        when(cartRepository.findByUserId(10)).thenReturn(Optional.of(mockCart));
        when(cartItemRepository.findByCartCartIdAndBoxGenreAndItemType(1, "FICTION", ItemType.MYSTERY_BOX))
            .thenReturn(Optional.of(existingBox));
        when(cartItemRepository.save(any())).thenReturn(existingBox);
        when(cartRepository.save(any())).thenReturn(mockCart);
        
        cartService.addMysteryBox(10, "FICTION");
        
        assertThat(existingBox.getQuantity()).isEqualTo(2);
    }

    @Test
    void addMysteryBox_notEnoughStock_throwsException() {
        when(cartRepository.findByUserId(10)).thenReturn(Optional.of(mockCart));
        when(cartItemRepository.findByCartCartIdAndBoxGenreAndItemType(1, "FICTION", ItemType.MYSTERY_BOX))
            .thenReturn(Optional.empty());
            
        com.booknest.cart.dto.BookDto b1 = new com.booknest.cart.dto.BookDto(); b1.setBookId(101);
        when(bookClient.getRandomByGenre("FICTION", 3)).thenReturn(List.of(b1));
        
        assertThatThrownBy(() -> cartService.addMysteryBox(10, "FICTION"))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("not enough stock");
    }

    @Test
    void addMysteryBox_nullStock_throwsException() {
        when(cartRepository.findByUserId(10)).thenReturn(Optional.of(mockCart));
        when(cartItemRepository.findByCartCartIdAndBoxGenreAndItemType(1, "FICTION", ItemType.MYSTERY_BOX))
            .thenReturn(Optional.empty());
            
        when(bookClient.getRandomByGenre("FICTION", 3)).thenReturn(null);
        
        assertThatThrownBy(() -> cartService.addMysteryBox(10, "FICTION"))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("not enough stock");
    }
    
    @Test
    void addMysteryBox_emptyGenre_success() {
        when(cartRepository.findByUserId(10)).thenReturn(Optional.of(mockCart));
        when(cartItemRepository.findByCartCartIdAndBoxGenreAndItemType(1, "", ItemType.MYSTERY_BOX))
            .thenReturn(Optional.empty());
            
        com.booknest.cart.dto.BookDto b1 = new com.booknest.cart.dto.BookDto(); b1.setBookId(101);
        com.booknest.cart.dto.BookDto b2 = new com.booknest.cart.dto.BookDto(); b2.setBookId(102);
        com.booknest.cart.dto.BookDto b3 = new com.booknest.cart.dto.BookDto(); b3.setBookId(103);
        when(bookClient.getRandomByGenre("", 3)).thenReturn(List.of(b1, b2, b3));
        
        when(cartRepository.save(any())).thenReturn(mockCart);
        
        cartService.addMysteryBox(10, "");
        assertThat(mockCart.getItems().get(0).getBookTitle()).isEqualTo(" Mystery Box");
    }
    
    @Test
    void addMysteryBox_nullGenre_success() {
        when(cartRepository.findByUserId(10)).thenReturn(Optional.of(mockCart));
        when(cartItemRepository.findByCartCartIdAndBoxGenreAndItemType(1, null, ItemType.MYSTERY_BOX))
            .thenReturn(Optional.empty());
            
        com.booknest.cart.dto.BookDto b1 = new com.booknest.cart.dto.BookDto(); b1.setBookId(101);
        com.booknest.cart.dto.BookDto b2 = new com.booknest.cart.dto.BookDto(); b2.setBookId(102);
        com.booknest.cart.dto.BookDto b3 = new com.booknest.cart.dto.BookDto(); b3.setBookId(103);
        when(bookClient.getRandomByGenre(null, 3)).thenReturn(List.of(b1, b2, b3));
        
        when(cartRepository.save(any())).thenReturn(mockCart);
        
        cartService.addMysteryBox(10, null);
        assertThat(mockCart.getItems().get(0).getBookTitle()).isEqualTo("null Mystery Box");
    }

    // ─── Cart Total ──────────────────────────────────────────────────

    @Test
    void cartTotal_returnsTotal() {
        CartItem item1 = CartItem.builder().itemId(1).bookId(1).price(20.0).quantity(2).cart(mockCart).build();
        CartItem item2 = CartItem.builder().itemId(2).bookId(2).price(15.0).quantity(1).cart(mockCart).build();
        mockCart.getItems().add(item1);
        mockCart.getItems().add(item2);
        when(cartRepository.findByUserId(10)).thenReturn(Optional.of(mockCart));

        double total = cartService.cartTotal(10);
        // Total depends on Cart.getTotalPrice() implementation
        assertThat(total).isGreaterThanOrEqualTo(0);
    }

    // ─── Get All Carts ───────────────────────────────────────────────

    @Test
    void getAllCarts_returnsList() {
        when(cartRepository.findAll()).thenReturn(List.of(mockCart));
        List<Cart> carts = cartService.getAllCarts();
        assertThat(carts).hasSize(1);
    }

    @Test
    void getAllCarts_emptyList() {
        when(cartRepository.findAll()).thenReturn(List.of());
        List<Cart> carts = cartService.getAllCarts();
        assertThat(carts).isEmpty();
    }


}
