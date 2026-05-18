package com.booknest.order.service;

import com.booknest.order.dto.request.PlaceOrderRequest;
import com.booknest.order.entity.Address;
import com.booknest.order.entity.Order;

import java.util.List;

public interface OrderService {
    Order getAllOrders(int orderId);
    List<Order> getAllOrders();
    Order placeOrder(PlaceOrderRequest request);
    Order onlinePayment(PlaceOrderRequest request);
    void changeStatus(String status, int orderId);
    void deleteOrder(int orderId);
    List<Order> getOrderByUserId(int userId);
    void storeAddress(Address address);
    List<Address> getAddressByCustomerId(int customerId);
    List<Address> getAllAddresses();
    Order getOrderById(int orderId);
}
