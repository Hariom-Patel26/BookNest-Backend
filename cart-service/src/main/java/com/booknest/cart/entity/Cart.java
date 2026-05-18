package com.booknest.cart.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "carts")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Cart {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private int cartId;

	@Column(nullable = false, unique = true)
	private int userId;

	@OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
	@Builder.Default
	private List<CartItem> items = new ArrayList<>();

	public double getTotalPrice() {
		return items.stream().mapToDouble(item -> item.getPrice() * item.getQuantity()).sum();
	}
}
