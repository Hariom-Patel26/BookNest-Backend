package com.booknest.order.repository;

import com.booknest.order.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Integer> {

    List<Order> findByUserId(int userId);

    List<Order> findByOrderStatus(Order.OrderStatus status);

    List<Order> findByOrderDateBetween(LocalDate start, LocalDate end);

    @Query("SELECT o FROM Order o WHERE o.userId = :userId ORDER BY o.orderId DESC")
    List<Order> findByUserIdOrderByOrderIdDesc(int userId);

    @Query("SELECT o FROM Order o ORDER BY o.orderId DESC")
    Optional<Order> findFirstByOrderByOrderIdDesc();
}
