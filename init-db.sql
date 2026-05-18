-- ============================================================================
-- BookNest – Docker MySQL initialization script
-- Creates all required databases on first container startup.
-- ============================================================================

CREATE DATABASE IF NOT EXISTS booknest_auth;
CREATE DATABASE IF NOT EXISTS booknest_books;
CREATE DATABASE IF NOT EXISTS booknest_cart;
CREATE DATABASE IF NOT EXISTS booknest_orders;
CREATE DATABASE IF NOT EXISTS booknest_wallet;
CREATE DATABASE IF NOT EXISTS booknest_reviews;
CREATE DATABASE IF NOT EXISTS booknest_notifications;
CREATE DATABASE IF NOT EXISTS booknest_wishlist;
