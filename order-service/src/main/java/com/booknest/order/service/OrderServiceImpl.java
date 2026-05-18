package com.booknest.order.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.booknest.order.client.BookClient;
import com.booknest.order.client.WalletClient;
import com.booknest.order.dto.request.AddMoneyRequest;
import com.booknest.order.dto.request.AddressRequest;
import com.booknest.order.dto.request.PlaceOrderRequest;
import com.booknest.order.entity.Address;
import com.booknest.order.entity.ItemType;
import com.booknest.order.entity.Order;
import com.booknest.order.entity.OrderItem;
import com.booknest.order.exception.OrderException;
import com.booknest.order.repository.AddressRepository;
import com.booknest.order.repository.OrderRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderServiceImpl implements OrderService {

	private static final String YOUR_ORDER_PREFIX = "Your order #";

	private final OrderRepository orderRepository;
	private final AddressRepository addressRepository;
	private final NotificationPublisher notificationPublisher;
	private final WalletClient walletClient;
	private final BookClient bookClient;

	@Override
	public Order getAllOrders(int orderId) {
		return getOrderById(orderId);
	}

	@Override
	public List<Order> getAllOrders() {
		return orderRepository.findAll();
	}

	@Override
	public Order getOrderById(int orderId) {
		return orderRepository.findById(orderId)
				.orElseThrow(() -> new OrderException.OrderNotFoundException("Order not found: " + orderId));
	}

    private void decrementStock(List<OrderItem> items) {
        for (OrderItem item : items) {
            if (item.getItemType() == ItemType.MYSTERY_BOX) {
                for (Integer bookId : item.getBoxBookIds()) {
                    bookClient.decrementStock(bookId, 1);
                }
            } else {
                bookClient.decrementStock(item.getBookId(), item.getQuantity());
            }
        }
    }

    @Override
    @Transactional
    public Order placeOrder(PlaceOrderRequest request) {
        Address address = buildAddress(request);
        List<OrderItem> orderItems = buildItems(request);

        decrementStock(orderItems);

        Order order = Order.builder().userId(request.getUserId()).orderDate(LocalDate.now())
                .amountPaid(request.getTotalAmount()).modeOfPayment(Order.PaymentMode.CASH_ON_DELIVERY)
                .orderStatus(Order.OrderStatus.PLACED).shippingAddress(address).items(new ArrayList<>()).build();

        Order savedOrder = orderRepository.save(order);
        orderItems.forEach(item -> item.setOrder(savedOrder));
        savedOrder.getItems().addAll(orderItems);
        Order result = orderRepository.save(savedOrder);

        log.info("COD Order placed: orderId={}, userId={}", result.getOrderId(), result.getUserId());

        notificationPublisher.publishSafe(result.getUserId(), "ORDER_PLACED",
                "Your COD order #" + result.getOrderId() + " has been placed successfully.");

        return result;
    }

    @Override
    @Transactional
    public Order onlinePayment(PlaceOrderRequest request) {
        Address address = buildAddress(request);
        List<OrderItem> orderItems = buildItems(request);

        decrementStock(orderItems);

        Order order = Order.builder().userId(request.getUserId()).orderDate(LocalDate.now())
                .amountPaid(request.getTotalAmount()).modeOfPayment(Order.PaymentMode.ONLINE_WALLET)
                .orderStatus(Order.OrderStatus.CONFIRMED).shippingAddress(address).items(new ArrayList<>()).build();

        Order savedOrder = orderRepository.save(order);
        orderItems.forEach(item -> item.setOrder(savedOrder));
        savedOrder.getItems().addAll(orderItems);
        Order result = orderRepository.save(savedOrder);

        // Deduct from wallet
        try {
            var wallet = walletClient.getByUserId(result.getUserId());
            walletClient.payMoney(wallet.getWalletId(), new com.booknest.order.dto.request.PayMoneyRequest(
                    result.getAmountPaid(), result.getOrderId(), "Payment for order #" + result.getOrderId()));
        } catch (Exception e) {
            log.error("Failed to deduct wallet money for order {}: {}", result.getOrderId(), e.getMessage());

            // Saga rollback
            restoreStock(orderItems);

            throw new OrderException.PaymentFailedException("Wallet payment failed: " + e.getMessage());
        }

        log.info("Online Order placed: orderId={}, userId={}, amount={}", result.getOrderId(), result.getUserId(),
                result.getAmountPaid());

        notificationPublisher.publishSafe(result.getUserId(), "PAYMENT_SUCCESS",
                "Wallet payment of ₹" + result.getAmountPaid() + " received for order #" + result.getOrderId());
        notificationPublisher.publishSafe(result.getUserId(), "ORDER_CONFIRMED",
                YOUR_ORDER_PREFIX + result.getOrderId() + " has been confirmed.");

        return result;
    }

    private void restoreStock(List<OrderItem> items) {
        for (OrderItem item : items) {
            try {
                if (item.getItemType() == ItemType.MYSTERY_BOX) {
                    for (Integer bookId : item.getBoxBookIds()) {
                        bookClient.incrementStock(bookId, 1);
                    }
                } else {
                    bookClient.incrementStock(item.getBookId(), item.getQuantity());
                }
                log.info("Rolled back stock for item={}", item.getBookTitle());
            } catch (Exception rollbackEx) {
                log.error("CRITICAL: Failed to rollback stock for item={}: {}", item.getBookTitle(),
                        rollbackEx.getMessage());
            }
        }
    }
	@Override
	@Transactional
	public void changeStatus(String status, int orderId) {
		Order order = getOrderById(orderId);
		Order.OrderStatus newStatus;
		try {
			newStatus = Order.OrderStatus.valueOf(status.toUpperCase());
		} catch (IllegalArgumentException e) {
			throw new OrderException.InvalidStatusException("Invalid status: " + status);
		}

		// --- Validation: Prevent changes if already CANCELLED or DELIVERED ---
		if (order.getOrderStatus() == Order.OrderStatus.CANCELLED) {
			throw new OrderException.OrderCancellationException("Cannot change status of a cancelled order.");
		}
		if (order.getOrderStatus() == Order.OrderStatus.DELIVERED) {
			throw new OrderException.InvalidStatusException("Cannot change status of a delivered order.");
		}

		order.setOrderStatus(newStatus);
		orderRepository.save(order);
		log.info("Order {} status changed to {}", orderId, status);

		String notifType = switch (order.getOrderStatus()) {
		case CONFIRMED -> "ORDER_CONFIRMED";
		case DISPATCHED -> "ORDER_DISPATCHED";
		case DELIVERED -> "ORDER_DELIVERED";
		case CANCELLED -> "ORDER_CANCELLED";
		default -> "GENERAL";
		};

		if (order.getOrderStatus() == Order.OrderStatus.CANCELLED) {
			refundIfApplicable(order);
			restoreStockIfApplicable(order);
		}

		notificationPublisher.publishSafe(order.getUserId(), notifType,
				YOUR_ORDER_PREFIX + orderId + " is now " + order.getOrderStatus().name() + ".");
	}

	@Override
	@Transactional
	public void deleteOrder(int orderId) {
		Order existing = getOrderById(orderId);
		refundIfApplicable(existing);
		restoreStockIfApplicable(existing);

		Integer userId = existing.getUserId();
		orderRepository.deleteById(orderId);

		notificationPublisher.publishSafe(userId, "ORDER_CANCELLED",
				YOUR_ORDER_PREFIX + orderId + " has been cancelled.");
	}

	@Override
	public List<Order> getOrderByUserId(int userId) {
		return orderRepository.findByUserIdOrderByOrderIdDesc(userId);
	}

	@Override
	@Transactional
	public void storeAddress(Address address) {
		addressRepository.save(address);
	}

	@Override
	public List<Address> getAddressByCustomerId(int customerId) {
		return addressRepository.findByCustomerId(customerId);
	}

	@Override
	public List<Address> getAllAddresses() {
		return addressRepository.findAll();
	}

	// ─── Helpers ─────────────────────────────────────────────────────────────

	private void refundIfApplicable(Order order) {
		if (order.isRefunded()) {
			log.info("Refund already processed for order #{}", order.getOrderId());
			return;
		}

		if (order.getModeOfPayment() == Order.PaymentMode.ONLINE_WALLET
				|| order.getModeOfPayment() == Order.PaymentMode.RAZORPAY) {

			double amount = order.getAmountPaid();
			if (amount > 0) {
				try {
					log.info("Initiating refund of ₹{} to wallet for user {} (Order #{})", amount, order.getUserId(),
							order.getOrderId());

					var wallet = walletClient.getByUserId(order.getUserId());
					if (wallet != null) {
						walletClient.addMoney(wallet.getWalletId(),
								new AddMoneyRequest(amount, "Refund for cancelled order #" + order.getOrderId()));
						order.setRefunded(true);
						orderRepository.save(order);
						log.info("Refund successful and flag set for order #{}", order.getOrderId());
					}
				} catch (Exception e) {
					log.error("Failed to process refund for order #{}: {}", order.getOrderId(), e.getMessage());
				}
			}
		} else {
			log.info("No refund required for COD order #{}", order.getOrderId());
		}
	}

    private void restoreStockIfApplicable(Order order) {
        if (order.isStockRestored()) {
            log.info("Stock already restored for order #{}", order.getOrderId());
            return;
        }

        log.info("Restoring stock for order #{}", order.getOrderId());
        restoreStock(order.getItems());
        order.setStockRestored(true);
        orderRepository.save(order);
    }
	private Address buildAddress(PlaceOrderRequest request) {
		if (request.getAddress() == null)
			return null;
		AddressRequest a = request.getAddress();
		return Address.builder().customerId(request.getUserId()).fullName(a.getFullName())
				.mobileNumber(a.getMobileNumber()).flatNumber(a.getFlatNumber()).city(a.getCity()).state(a.getState())
				.pincode(a.getPincode()).build();
	}

	private List<OrderItem> buildItems(PlaceOrderRequest request) {
		if (request.getItems() == null)
			return new ArrayList<>();
			
		return request.getItems().stream().map(i -> OrderItem.builder()
				.bookId(i.getBookId())
				.bookTitle(i.getBookTitle())
				.price(i.getPrice())
				.quantity(i.getQuantity())
				// IMPORTANT: These two lines map the Mystery Box data!
				.itemType(i.getItemType() != null ? i.getItemType() : ItemType.BOOK)
				.boxBookIds(i.getBoxBookIds() != null ? i.getBoxBookIds() : new ArrayList<>())
				.build()).toList();
	}
}
