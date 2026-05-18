package com.booknest.cart.entity;

/**
 * Discriminates a regular book line from a Mystery Box line in the cart.
 * Defaults to BOOK so existing rows keep working without migration.
 */
public enum ItemType {
    BOOK,
    MYSTERY_BOX
}
