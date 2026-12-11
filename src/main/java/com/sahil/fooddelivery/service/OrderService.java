package com.sahil.fooddelivery.service;

import com.sahil.fooddelivery.dto.OrderResponse;
import com.sahil.fooddelivery.dto.PlaceOrderRequest;
import com.sahil.fooddelivery.entity.*;
import com.sahil.fooddelivery.exception.BadRequestException;
import com.sahil.fooddelivery.exception.ResourceNotFoundException;
import com.sahil.fooddelivery.repository.CartRepository;
import com.sahil.fooddelivery.repository.OrderRepository;
import com.sahil.fooddelivery.security.CurrentUserService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final CurrentUserService currentUserService;
    private final RestaurantService restaurantService;

    public OrderService(OrderRepository orderRepository,
                        CartRepository cartRepository,
                        CurrentUserService currentUserService,
                        RestaurantService restaurantService) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.currentUserService = currentUserService;
        this.restaurantService = restaurantService;
    }

    /**
     * Converts the current customer's cart into an order for the cart's restaurant,
     * capturing each menu item's price at the time of ordering.
     */
    @Transactional
    public OrderResponse placeOrder(PlaceOrderRequest request) {
        User customer = currentUserService.getCurrentUser();
        Cart cart = cartRepository.findByUserId(customer.getId())
                .orElseThrow(() -> new BadRequestException("Your cart is empty"));

        if (cart.getItems().isEmpty() || cart.getRestaurant() == null) {
            throw new BadRequestException("Your cart is empty");
        }

        Order order = new Order(customer, cart.getRestaurant(), request.deliveryAddress());
        BigDecimal total = BigDecimal.ZERO;

        for (CartItem item : cart.getItems()) {
            MenuItem menuItem = item.getMenuItem();
            if (!menuItem.isAvailable()) {
                throw new BadRequestException(menuItem.getName() + " is no longer available");
            }
            OrderItem orderItem = new OrderItem(menuItem, item.getQuantity(), menuItem.getPrice());
            order.addItem(orderItem);
            total = total.add(orderItem.getLineTotal());
        }

        order.setTotalAmount(total);
        Order saved = orderRepository.save(order);

        cart.getItems().clear();
        cart.setRestaurant(null);
        cartRepository.save(cart);

        return OrderResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> myOrders() {
        User customer = currentUserService.getCurrentUser();
        return orderRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId()).stream()
                .map(OrderResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getMyOrder(Long orderId) {
        User customer = currentUserService.getCurrentUser();
        Order order = orderRepository.findByIdAndCustomerId(orderId, customer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        return OrderResponse.from(order);
    }

    /** Orders for a restaurant — visible to that restaurant's owner or an admin. */
    @Transactional(readOnly = true)
    public List<OrderResponse> restaurantOrders(Long restaurantId) {
        Restaurant restaurant = restaurantService.getRestaurant(restaurantId);
        requireRestaurantManager(restaurant);
        return orderRepository.findByRestaurantIdOrderByCreatedAtDesc(restaurantId).stream()
                .map(OrderResponse::from)
                .toList();
    }

    @Transactional
    public OrderResponse updateStatus(Long orderId, OrderStatus status) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        requireRestaurantManager(order.getRestaurant());
        order.setStatus(status);
        return OrderResponse.from(orderRepository.save(order));
    }

    private void requireRestaurantManager(Restaurant restaurant) {
        User current = currentUserService.getCurrentUser();
        boolean isAdmin = current.getRole() == Role.ADMIN;
        boolean isOwner = restaurant.getOwner().getId().equals(current.getId());
        if (!isAdmin && !isOwner) {
            throw new AccessDeniedException("You do not manage this restaurant's orders");
        }
    }
}
