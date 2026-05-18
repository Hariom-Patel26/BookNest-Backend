package com.booknest.wallet.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "wallets")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Wallet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int walletId;

    @Column(nullable = false, unique = true)
    private int userId;

    @Column(nullable = false)
    @Builder.Default
    private double currentBalance = 0.0;

    @OneToMany(mappedBy = "wallet", cascade = CascadeType.ALL,
               orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<Statement> statements = new ArrayList<>();
}
