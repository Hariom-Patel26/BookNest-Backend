package com.booknest.order;

import com.booknest.order.client.BookClient;
import com.booknest.order.client.WalletClient;
import com.booknest.order.dto.request.AddressRequest;
import com.booknest.order.dto.request.OrderItemRequest;
import com.booknest.order.dto.request.PlaceOrderRequest;
import com.booknest.order.dto.response.WalletResponse;
import com.booknest.order.entity.Address;
import com.booknest.order.entity.Order;
import com.booknest.order.entity.OrderItem;
import com.booknest.order.exception.OrderException;
import com.booknest.order.repository.AddressRepository;
import com.booknest.order.repository.OrderRepository;
import com.booknest.order.service.NotificationPublisher;
import com.booknest.order.service.OrderServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import com.booknest.order.entity.ItemType;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private OrderRepository orderRepository;
    @Mock private AddressRepository addressRepository;
    @Mock private NotificationPublisher notificationPublisher;
    @Mock private WalletClient walletClient;
    @Mock private BookClient bookClient;

    @InjectMocks private OrderServiceImpl orderService;

    private Order mockOrder;
    private OrderItem mockItem;
    private Address mockAddress;
    private PlaceOrderRequest placeOrderRequest;

    @BeforeEach
    void setUp() {
        mockAddress = Address.builder()
                .addressId(1).customerId(10).fullName("John Doe")
                .mobileNumber("9999999999").flatNumber("A-101")
                .city("Delhi").state("Delhi").pincode(110001).build();

        mockItem = OrderItem.builder()
                .orderItemId(1).bookId(100).bookTitle("Clean Code")
                .price(499.0).quantity(2).build();

        mockOrder = Order.builder()
                .orderId(1).userId(10).orderDate(LocalDate.now())
                .amountPaid(998.0).modeOfPayment(Order.PaymentMode.CASH_ON_DELIVERY)
                .orderStatus(Order.OrderStatus.PLACED)
                .shippingAddress(mockAddress)
                .items(new ArrayList<>(List.of(mockItem)))
                .isRefunded(false).isStockRestored(false)
                .build();
        mockItem.setOrder(mockOrder);

        AddressRequest addressReq = AddressRequest.builder()
                .fullName("John Doe").mobileNumber("9999999999")
                .flatNumber("A-101").city("Delhi").state("Delhi").pincode(110001).build();

        OrderItemRequest itemReq = OrderItemRequest.builder()
                .bookId(100).bookTitle("Clean Code").price(499.0).quantity(2).build();

        placeOrderRequest = PlaceOrderRequest.builder()
                .userId(10).paymentMode("CASH_ON_DELIVERY")
                .address(addressReq).items(List.of(itemReq))
                .totalAmount(998.0).build();
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // getAllOrders(int orderId) — delegates to getOrderById
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenExistingId_whenGetAllOrdersById_thenReturnOrder() {
        // Given
        when(orderRepository.findById(1)).thenReturn(Optional.of(mockOrder));

        // When
        Order result = orderService.getAllOrders(1);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getOrderId()).isEqualTo(1);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // getAllOrders() — returns all orders
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void whenGetAllOrders_thenReturnList() {
        // Given
        when(orderRepository.findAll()).thenReturn(List.of(mockOrder));

        // When
        List<Order> result = orderService.getAllOrders();

        // Then
        assertThat(result).hasSize(1);
    }

    @Test
    void givenNoOrders_whenGetAllOrders_thenReturnEmptyList() {
        // Given
        when(orderRepository.findAll()).thenReturn(List.of());

        // When & Then
        assertThat(orderService.getAllOrders()).isEmpty();
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // getOrderById — found vs not found
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenExistingId_whenGetOrderById_thenReturnOrder() {
        // Given
        when(orderRepository.findById(1)).thenReturn(Optional.of(mockOrder));

        // When
        Order result = orderService.getOrderById(1);

        // Then
        assertThat(result.getUserId()).isEqualTo(10);
    }

    @Test
    void givenNonExistingId_whenGetOrderById_thenThrowNotFoundException() {
        // Given
        when(orderRepository.findById(99)).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> orderService.getOrderById(99))
                .isInstanceOf(OrderException.OrderNotFoundException.class)
                .hasMessageContaining("Order not found: 99");
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // placeOrder (COD)
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenValidRequest_whenPlaceOrder_thenCreateCodOrder() {
        // Given
        when(bookClient.decrementStock(anyInt(), anyInt())).thenReturn(Map.of("message", "ok"));
        when(orderRepository.save(any(Order.class))).thenReturn(mockOrder);

        // When
        Order result = orderService.placeOrder(placeOrderRequest);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getOrderId()).isEqualTo(1);
        verify(bookClient).decrementStock(100, 2);
        verify(notificationPublisher).publishSafe(eq(10), eq("ORDER_PLACED"), anyString());
    }

    @Test
    void givenNullAddress_whenPlaceOrder_thenOrderCreatedWithNullAddress() {
        // Given — buildAddress returns null when address is null
        PlaceOrderRequest noAddress = PlaceOrderRequest.builder()
                .userId(10).paymentMode("COD").items(List.of(
                    OrderItemRequest.builder().bookId(1).bookTitle("X").price(10).quantity(1).build()
                )).totalAmount(10).address(null).build();
        when(bookClient.decrementStock(anyInt(), anyInt())).thenReturn(Map.of());
        when(orderRepository.save(any(Order.class))).thenReturn(mockOrder);

        // When
        Order result = orderService.placeOrder(noAddress);

        // Then
        assertThat(result).isNotNull();
    }

    @Test
    void givenNullItems_whenPlaceOrder_thenOrderCreatedWithEmptyItems() {
        // Given — buildItems returns empty list when items is null
        PlaceOrderRequest noItems = PlaceOrderRequest.builder()
                .userId(10).paymentMode("COD").items(null).totalAmount(0)
                .address(AddressRequest.builder().fullName("A").build()).build();
        when(orderRepository.save(any(Order.class))).thenReturn(mockOrder);

        // When
        Order result = orderService.placeOrder(noItems);

        // Then
        assertThat(result).isNotNull();
        verify(bookClient, never()).decrementStock(anyInt(), anyInt());
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // onlinePayment — success + wallet failure + saga rollback
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenValidRequest_whenOnlinePayment_thenDeductWalletAndConfirm() {
        // Given
        WalletResponse wallet = WalletResponse.builder().walletId(5).userId(10).currentBalance(2000).build();
        when(bookClient.decrementStock(anyInt(), anyInt())).thenReturn(Map.of());
        when(orderRepository.save(any(Order.class))).thenReturn(mockOrder);
        when(walletClient.getByUserId(10)).thenReturn(wallet);
        when(walletClient.payMoney(anyInt(), any())).thenReturn(wallet);

        // When
        Order result = orderService.onlinePayment(placeOrderRequest);

        // Then
        assertThat(result).isNotNull();
        verify(walletClient).payMoney(eq(5), any());
        verify(notificationPublisher).publishSafe(eq(10), eq("PAYMENT_SUCCESS"), anyString());
        verify(notificationPublisher).publishSafe(eq(10), eq("ORDER_CONFIRMED"), anyString());
    }

    @Test
    void givenWalletFailure_whenOnlinePayment_thenSagaRollbackAndThrow() {
        // Given — wallet throws after stock was decremented
        when(bookClient.decrementStock(anyInt(), anyInt())).thenReturn(Map.of());
        when(orderRepository.save(any(Order.class))).thenReturn(mockOrder);
        when(walletClient.getByUserId(10)).thenThrow(new RuntimeException("Wallet down"));

        // When & Then
        assertThatThrownBy(() -> orderService.onlinePayment(placeOrderRequest))
                .isInstanceOf(OrderException.PaymentFailedException.class)
                .hasMessageContaining("Wallet payment failed");

        // Verify saga rollback: stock restored
        verify(bookClient).incrementStock(100, 2);
    }

    @Test
    void givenWalletAndRollbackBothFail_whenOnlinePayment_thenStillThrowPaymentFailed() {
        // Given — both wallet and stock rollback throw (CRITICAL log path)
        when(bookClient.decrementStock(anyInt(), anyInt())).thenReturn(Map.of());
        when(orderRepository.save(any(Order.class))).thenReturn(mockOrder);
        when(walletClient.getByUserId(10)).thenThrow(new RuntimeException("Wallet down"));
        when(bookClient.incrementStock(anyInt(), anyInt())).thenThrow(new RuntimeException("Book service down"));

        // When & Then — still throws PaymentFailedException
        assertThatThrownBy(() -> orderService.onlinePayment(placeOrderRequest))
                .isInstanceOf(OrderException.PaymentFailedException.class);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // changeStatus — all switch branches + validation guards
    // ═══════════════════════════════════════════════════════════════════════════

    @Nested
    class ChangeStatusTests {

        @Test
        void givenValidStatus_whenChangeToConfirmed_thenUpdateAndNotify() {
            // Given
            when(orderRepository.findById(1)).thenReturn(Optional.of(mockOrder));
            when(orderRepository.save(any())).thenReturn(mockOrder);

            // When
            orderService.changeStatus("CONFIRMED", 1);

            // Then
            assertThat(mockOrder.getOrderStatus()).isEqualTo(Order.OrderStatus.CONFIRMED);
            verify(notificationPublisher).publishSafe(eq(10), eq("ORDER_CONFIRMED"), anyString());
        }

        @Test
        void givenValidStatus_whenChangeToDispatched_thenNotifyDispatched() {
            // Given
            when(orderRepository.findById(1)).thenReturn(Optional.of(mockOrder));
            when(orderRepository.save(any())).thenReturn(mockOrder);

            // When
            orderService.changeStatus("DISPATCHED", 1);

            // Then
            assertThat(mockOrder.getOrderStatus()).isEqualTo(Order.OrderStatus.DISPATCHED);
            verify(notificationPublisher).publishSafe(eq(10), eq("ORDER_DISPATCHED"), anyString());
        }

        @Test
        void givenValidStatus_whenChangeToDelivered_thenNotifyDelivered() {
            // Given
            when(orderRepository.findById(1)).thenReturn(Optional.of(mockOrder));
            when(orderRepository.save(any())).thenReturn(mockOrder);

            // When
            orderService.changeStatus("DELIVERED", 1);

            // Then
            assertThat(mockOrder.getOrderStatus()).isEqualTo(Order.OrderStatus.DELIVERED);
            verify(notificationPublisher).publishSafe(eq(10), eq("ORDER_DELIVERED"), anyString());
        }

        @Test
        void givenValidStatus_whenChangeToCancelled_thenRefundAndRestoreStock() {
            // Given — online wallet order so refund path is triggered
            mockOrder.setModeOfPayment(Order.PaymentMode.ONLINE_WALLET);
            WalletResponse wallet = WalletResponse.builder().walletId(5).userId(10).build();
            when(orderRepository.findById(1)).thenReturn(Optional.of(mockOrder));
            when(orderRepository.save(any())).thenReturn(mockOrder);
            when(walletClient.getByUserId(10)).thenReturn(wallet);
            when(walletClient.addMoney(anyInt(), any())).thenReturn(wallet);
            when(bookClient.incrementStock(anyInt(), anyInt())).thenReturn(Map.of());

            // When
            orderService.changeStatus("CANCELLED", 1);

            // Then
            assertThat(mockOrder.getOrderStatus()).isEqualTo(Order.OrderStatus.CANCELLED);
            verify(notificationPublisher).publishSafe(eq(10), eq("ORDER_CANCELLED"), anyString());
            verify(walletClient).addMoney(eq(5), any());
            verify(bookClient).incrementStock(100, 2);
        }

        @Test
        void givenPlacedStatus_whenChangeTo_PLACED_thenNotifyGeneral() {
            // Given — PLACED status hits the default switch branch
            when(orderRepository.findById(1)).thenReturn(Optional.of(mockOrder));
            when(orderRepository.save(any())).thenReturn(mockOrder);

            // When
            orderService.changeStatus("PLACED", 1);

            // Then
            verify(notificationPublisher).publishSafe(eq(10), eq("GENERAL"), anyString());
        }

        @Test
        void givenInvalidStatusString_whenChangeStatus_thenThrowInvalidStatus() {
            // Given
            when(orderRepository.findById(1)).thenReturn(Optional.of(mockOrder));

            // When & Then
            assertThatThrownBy(() -> orderService.changeStatus("INVALID_STATUS", 1))
                    .isInstanceOf(OrderException.InvalidStatusException.class)
                    .hasMessageContaining("Invalid status: INVALID_STATUS");
        }

        @Test
        void givenCancelledOrder_whenChangeStatus_thenThrowCancellationException() {
            // Given
            mockOrder.setOrderStatus(Order.OrderStatus.CANCELLED);
            when(orderRepository.findById(1)).thenReturn(Optional.of(mockOrder));

            // When & Then
            assertThatThrownBy(() -> orderService.changeStatus("CONFIRMED", 1))
                    .isInstanceOf(OrderException.OrderCancellationException.class)
                    .hasMessageContaining("Cannot change status of a cancelled order");
        }

        @Test
        void givenDeliveredOrder_whenChangeStatus_thenThrowInvalidStatus() {
            // Given
            mockOrder.setOrderStatus(Order.OrderStatus.DELIVERED);
            when(orderRepository.findById(1)).thenReturn(Optional.of(mockOrder));

            // When & Then
            assertThatThrownBy(() -> orderService.changeStatus("CONFIRMED", 1))
                    .isInstanceOf(OrderException.InvalidStatusException.class)
                    .hasMessageContaining("Cannot change status of a delivered order");
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // deleteOrder
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenExistingCodOrder_whenDeleteOrder_thenDeleteAndNotify() {
        // Given — COD order: refund not applicable, stock restored
        when(orderRepository.findById(1)).thenReturn(Optional.of(mockOrder));
        when(bookClient.incrementStock(anyInt(), anyInt())).thenReturn(Map.of());
        when(orderRepository.save(any())).thenReturn(mockOrder);

        // When
        orderService.deleteOrder(1);

        // Then
        verify(orderRepository).deleteById(1);
        verify(notificationPublisher).publishSafe(eq(10), eq("ORDER_CANCELLED"), anyString());
    }

    @Test
    void givenOnlineWalletOrder_whenDeleteOrder_thenRefundAndDeleteAndNotify() {
        // Given — ONLINE_WALLET order: triggers refund
        mockOrder.setModeOfPayment(Order.PaymentMode.ONLINE_WALLET);
        WalletResponse wallet = WalletResponse.builder().walletId(5).build();
        when(orderRepository.findById(1)).thenReturn(Optional.of(mockOrder));
        when(walletClient.getByUserId(10)).thenReturn(wallet);
        when(walletClient.addMoney(anyInt(), any())).thenReturn(wallet);
        when(bookClient.incrementStock(anyInt(), anyInt())).thenReturn(Map.of());
        when(orderRepository.save(any())).thenReturn(mockOrder);

        // When
        orderService.deleteOrder(1);

        // Then
        verify(walletClient).addMoney(eq(5), any());
        verify(orderRepository).deleteById(1);
    }

    @Test
    void givenNonExistingId_whenDeleteOrder_thenThrowNotFoundException() {
        // Given
        when(orderRepository.findById(99)).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> orderService.deleteOrder(99))
                .isInstanceOf(OrderException.OrderNotFoundException.class);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // refundIfApplicable — all branches
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenAlreadyRefunded_whenDeleteOrder_thenSkipRefund() {
        // Given — refund already processed
        mockOrder.setModeOfPayment(Order.PaymentMode.ONLINE_WALLET);
        mockOrder.setRefunded(true);
        when(orderRepository.findById(1)).thenReturn(Optional.of(mockOrder));
        when(bookClient.incrementStock(anyInt(), anyInt())).thenReturn(Map.of());
        when(orderRepository.save(any())).thenReturn(mockOrder);

        // When
        orderService.deleteOrder(1);

        // Then — wallet should NOT be called
        verify(walletClient, never()).getByUserId(anyInt());
        verify(walletClient, never()).addMoney(anyInt(), any());
    }

    @Test
    void givenRazorpayOrder_whenDeleteOrder_thenRefundViaWallet() {
        // Given — RAZORPAY order: also triggers refund path
        mockOrder.setModeOfPayment(Order.PaymentMode.RAZORPAY);
        WalletResponse wallet = WalletResponse.builder().walletId(5).build();
        when(orderRepository.findById(1)).thenReturn(Optional.of(mockOrder));
        when(walletClient.getByUserId(10)).thenReturn(wallet);
        when(walletClient.addMoney(anyInt(), any())).thenReturn(wallet);
        when(bookClient.incrementStock(anyInt(), anyInt())).thenReturn(Map.of());
        when(orderRepository.save(any())).thenReturn(mockOrder);

        // When
        orderService.deleteOrder(1);

        // Then
        verify(walletClient).addMoney(eq(5), any());
    }

    @Test
    void givenZeroAmount_whenDeleteOnlineOrder_thenSkipRefund() {
        // Given — amount is 0 so no actual refund even though online
        mockOrder.setModeOfPayment(Order.PaymentMode.ONLINE_WALLET);
        mockOrder.setAmountPaid(0.0);
        when(orderRepository.findById(1)).thenReturn(Optional.of(mockOrder));
        when(bookClient.incrementStock(anyInt(), anyInt())).thenReturn(Map.of());
        when(orderRepository.save(any())).thenReturn(mockOrder);

        // When
        orderService.deleteOrder(1);

        // Then — wallet not called because amount <= 0
        verify(walletClient, never()).addMoney(anyInt(), any());
    }

    @Test
    void givenWalletReturnsNull_whenRefund_thenSkipAddMoney() {
        // Given — wallet lookup returns null
        mockOrder.setModeOfPayment(Order.PaymentMode.ONLINE_WALLET);
        when(orderRepository.findById(1)).thenReturn(Optional.of(mockOrder));
        when(walletClient.getByUserId(10)).thenReturn(null);
        when(bookClient.incrementStock(anyInt(), anyInt())).thenReturn(Map.of());
        when(orderRepository.save(any())).thenReturn(mockOrder);

        // When
        orderService.deleteOrder(1);

        // Then — addMoney not called because wallet is null
        verify(walletClient, never()).addMoney(anyInt(), any());
    }

    @Test
    void givenWalletThrows_whenRefund_thenCatchAndContinue() {
        // Given — wallet throws during refund (catch block)
        mockOrder.setModeOfPayment(Order.PaymentMode.ONLINE_WALLET);
        when(orderRepository.findById(1)).thenReturn(Optional.of(mockOrder));
        when(walletClient.getByUserId(10)).thenThrow(new RuntimeException("Wallet down"));
        when(bookClient.incrementStock(anyInt(), anyInt())).thenReturn(Map.of());
        when(orderRepository.save(any())).thenReturn(mockOrder);

        // When — should NOT throw
        orderService.deleteOrder(1);

        // Then — continues to stock restore and delete
        verify(orderRepository).deleteById(1);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // restoreStockIfApplicable — all branches
    // ═══════════════════════════════════════════════════════════════════════════


    @Test
    void givenStockRestoreFails_whenDeleteOrder_thenCatchAndContinue() {
        // Given — incrementStock throws (catch block in restoreStockIfApplicable)
        when(orderRepository.findById(1)).thenReturn(Optional.of(mockOrder));
        when(bookClient.incrementStock(anyInt(), anyInt())).thenThrow(new RuntimeException("Book service down"));
        when(orderRepository.save(any())).thenReturn(mockOrder);

        // When — should NOT throw
        orderService.deleteOrder(1);

        // Then — still deletes the order
        verify(orderRepository).deleteById(1);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // getOrderByUserId
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenUserId_whenGetOrderByUserId_thenReturnList() {
        // Given
        when(orderRepository.findByUserIdOrderByOrderIdDesc(10)).thenReturn(List.of(mockOrder));

        // When
        List<Order> result = orderService.getOrderByUserId(10);

        // Then
        assertThat(result).hasSize(1);
    }

    @Test
    void givenUserId_whenGetOrderByUserId_thenReturnEmptyList() {
        // Given
        when(orderRepository.findByUserIdOrderByOrderIdDesc(99)).thenReturn(List.of());

        // When & Then
        assertThat(orderService.getOrderByUserId(99)).isEmpty();
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Address operations
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenAddress_whenStoreAddress_thenSave() {
        // Given
        Mockito.doReturn(mockAddress).when(addressRepository).save(any(Address.class));

        // When
        orderService.storeAddress(mockAddress);

        // Then
        verify(addressRepository).save(mockAddress);
    }

    @Test
    void givenCustomerId_whenGetAddressByCustomerId_thenReturnList() {
        // Given
        when(addressRepository.findByCustomerId(10)).thenReturn(List.of(mockAddress));

        // When & Then
        assertThat(orderService.getAddressByCustomerId(10)).hasSize(1);
    }

    @Test
    void givenCustomerId_whenGetAddressByCustomerId_thenReturnEmptyList() {
        // Given
        when(addressRepository.findByCustomerId(99)).thenReturn(List.of());

        // When & Then
        assertThat(orderService.getAddressByCustomerId(99)).isEmpty();
    }

    @Test
    void whenGetAllAddresses_thenReturnList() {
        // Given
        when(addressRepository.findAll()).thenReturn(List.of(mockAddress));

        // When & Then
        assertThat(orderService.getAllAddresses()).hasSize(1);
    }

    @Test
    void whenGetAllAddresses_thenReturnEmptyList() {
        // Given
        when(addressRepository.findAll()).thenReturn(List.of());

        // When & Then
        assertThat(orderService.getAllAddresses()).isEmpty();
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Mystery Box path coverage — placeOrder
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenMysteryBoxItem_whenPlaceOrder_thenDecrementEachBoxBookId() {
        // Given
        OrderItemRequest mysteryItem = OrderItemRequest.builder()
                .bookTitle("Mystery Box").price(300).quantity(1)
                .itemType(ItemType.MYSTERY_BOX)
                .boxBookIds(List.of(10, 20, 30)).build();
        PlaceOrderRequest req = PlaceOrderRequest.builder()
                .userId(10).paymentMode("COD").totalAmount(300)
                .items(List.of(mysteryItem)).build();

        when(bookClient.decrementStock(anyInt(), anyInt())).thenReturn(Map.of());
        when(orderRepository.save(any(Order.class))).thenReturn(mockOrder);

        // When
        Order result = orderService.placeOrder(req);

        // Then — each box book decremented by 1
        assertThat(result).isNotNull();
        verify(bookClient).decrementStock(10, 1);
        verify(bookClient).decrementStock(20, 1);
        verify(bookClient).decrementStock(30, 1);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Mystery Box path coverage — onlinePayment
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenMysteryBoxItem_whenOnlinePayment_thenDecrementEachBoxBookId() {
        // Given
        OrderItemRequest mysteryItem = OrderItemRequest.builder()
                .bookTitle("Mystery Box").price(300).quantity(1)
                .itemType(ItemType.MYSTERY_BOX)
                .boxBookIds(List.of(10, 20, 30)).build();
        PlaceOrderRequest req = PlaceOrderRequest.builder()
                .userId(10).paymentMode("ONLINE_WALLET").totalAmount(300)
                .items(List.of(mysteryItem)).build();

        WalletResponse wallet = WalletResponse.builder().walletId(5).userId(10).currentBalance(2000).build();
        when(bookClient.decrementStock(anyInt(), anyInt())).thenReturn(Map.of());
        when(orderRepository.save(any(Order.class))).thenReturn(mockOrder);
        when(walletClient.getByUserId(10)).thenReturn(wallet);
        when(walletClient.payMoney(anyInt(), any())).thenReturn(wallet);

        // When
        Order result = orderService.onlinePayment(req);

        // Then
        assertThat(result).isNotNull();
        verify(bookClient).decrementStock(10, 1);
        verify(bookClient).decrementStock(20, 1);
        verify(bookClient).decrementStock(30, 1);
    }

    @Test
    void givenMysteryBoxItem_whenWalletFails_thenSagaRollbackRestoresBoxBooks() {
        // Given — Mystery Box items should have incrementStock called for each boxBookId
        OrderItemRequest mysteryItem = OrderItemRequest.builder()
                .bookTitle("Mystery Box").price(300).quantity(1)
                .itemType(ItemType.MYSTERY_BOX)
                .boxBookIds(List.of(10, 20, 30)).build();
        PlaceOrderRequest req = PlaceOrderRequest.builder()
                .userId(10).paymentMode("ONLINE_WALLET").totalAmount(300)
                .items(List.of(mysteryItem)).build();

        when(bookClient.decrementStock(anyInt(), anyInt())).thenReturn(Map.of());
        when(orderRepository.save(any(Order.class))).thenReturn(mockOrder);
        when(walletClient.getByUserId(10)).thenThrow(new RuntimeException("Wallet down"));

        // When & Then
        assertThatThrownBy(() -> orderService.onlinePayment(req))
                .isInstanceOf(OrderException.PaymentFailedException.class);

        // Verify saga rollback for Mystery Box
        verify(bookClient).incrementStock(10, 1);
        verify(bookClient).incrementStock(20, 1);
        verify(bookClient).incrementStock(30, 1);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // restoreStockIfApplicable — already restored guard
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenAlreadyRestoredStock_whenDeleteOrder_thenSkipRestore() {
        // Given
        mockOrder.setStockRestored(true);
        when(orderRepository.findById(1)).thenReturn(Optional.of(mockOrder));

        // When
        orderService.deleteOrder(1);

        // Then — incrementStock should NOT be called
        verify(bookClient, never()).incrementStock(anyInt(), anyInt());
        verify(orderRepository).deleteById(1);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // restoreStockIfApplicable — Mystery Box item restore
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenMysteryBoxInOrder_whenDeleteOrder_thenRestoreEachBoxBook() {
        // Given
        OrderItem mysteryItem = OrderItem.builder()
                .orderItemId(2).bookTitle("Mystery Box").price(300).quantity(1)
                .itemType(ItemType.MYSTERY_BOX)
                .boxBookIds(List.of(10, 20, 30)).build();
        mysteryItem.setOrder(mockOrder);
        mockOrder.setItems(new ArrayList<>(List.of(mysteryItem)));

        when(orderRepository.findById(1)).thenReturn(Optional.of(mockOrder));
        when(bookClient.incrementStock(anyInt(), anyInt())).thenReturn(Map.of());
        when(orderRepository.save(any())).thenReturn(mockOrder);

        // When
        orderService.deleteOrder(1);

        // Then
        verify(bookClient).incrementStock(10, 1);
        verify(bookClient).incrementStock(20, 1);
        verify(bookClient).incrementStock(30, 1);
        verify(orderRepository).deleteById(1);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // changeStatus to CANCELLED — Mystery Box restore
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenMysteryBoxOrder_whenCancelStatus_thenRefundAndRestoreBoxBooks() {
        // Given
        mockOrder.setModeOfPayment(Order.PaymentMode.ONLINE_WALLET);
        OrderItem mysteryItem = OrderItem.builder()
                .orderItemId(2).bookTitle("Mystery Box").price(300).quantity(1)
                .itemType(ItemType.MYSTERY_BOX)
                .boxBookIds(List.of(10, 20, 30)).build();
        mysteryItem.setOrder(mockOrder);
        mockOrder.setItems(new ArrayList<>(List.of(mysteryItem)));

        WalletResponse wallet = WalletResponse.builder().walletId(5).userId(10).build();
        when(orderRepository.findById(1)).thenReturn(Optional.of(mockOrder));
        when(orderRepository.save(any())).thenReturn(mockOrder);
        when(walletClient.getByUserId(10)).thenReturn(wallet);
        when(walletClient.addMoney(anyInt(), any())).thenReturn(wallet);
        when(bookClient.incrementStock(anyInt(), anyInt())).thenReturn(Map.of());

        // When
        orderService.changeStatus("CANCELLED", 1);

        // Then
        verify(bookClient).incrementStock(10, 1);
        verify(bookClient).incrementStock(20, 1);
        verify(bookClient).incrementStock(30, 1);
        verify(walletClient).addMoney(eq(5), any());
    }
}

