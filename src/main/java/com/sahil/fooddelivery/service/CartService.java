package com.sahil.fooddelivery.service;

import com.sahil.fooddelivery.dto.AddToCartRequest;
import com.sahil.fooddelivery.dto.CartResponse;
import com.sahil.fooddelivery.entity.*;
import com.sahil.fooddelivery.exception.BadRequestException;
import com.sahil.fooddelivery.exception.ResourceNotFoundException;
import com.sahil.fooddelivery.repository.CartRepository;
import com.sahil.fooddelivery.repository.MenuItemRepository;
import com.sahil.fooddelivery.security.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final MenuItemRepository menuItemRepository;
    private final CurrentUserService currentUserService;

    public CartService(CartRepository cartRepository,
                       MenuItemRepository menuItemRepository,
                       CurrentUserService currentUserService) {
        this.cartRepository = cartRepository;
        this.menuItemRepository = menuItemRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public CartResponse getCart() {
        return CartResponse.from(getOrCreateCart());
    }

    @Transactional
    public CartResponse addItem(AddToCartRequest request) {
        Cart cart = getOrCreateCart();
        MenuItem menuItem = menuItemRepository.findById(request.menuItemId())
                .orElseThrow(() -> new ResourceNotFoundException("MenuItem", request.menuItemId()));

        if (!menuItem.isAvailable()) {
            throw new BadRequestException(menuItem.getName() + " is currently unavailable");
        }

        Restaurant itemRestaurant = menuItem.getRestaurant();
        // A cart may only hold items from one restaurant; switching restaurants clears it.
        if (cart.getRestaurant() != null && !cart.getRestaurant().getId().equals(itemRestaurant.getId())) {
            cart.getItems().clear();
        }
        cart.setRestaurant(itemRestaurant);

        CartItem existing = cart.getItems().stream()
                .filter(i -> i.getMenuItem().getId().equals(menuItem.getId()))
                .findFirst()
                .orElse(null);

        if (existing != null) {
            existing.setQuantity(existing.getQuantity() + request.quantity());
        } else {
            cart.getItems().add(new CartItem(cart, menuItem, request.quantity()));
        }

        return CartResponse.from(cartRepository.save(cart));
    }

    @Transactional
    public CartResponse removeItem(Long menuItemId) {
        Cart cart = getOrCreateCart();
        boolean removed = cart.getItems().removeIf(i -> i.getMenuItem().getId().equals(menuItemId));
        if (!removed) {
            throw new ResourceNotFoundException("No cart item for menu item id " + menuItemId);
        }
        if (cart.getItems().isEmpty()) {
            cart.setRestaurant(null);
        }
        return CartResponse.from(cartRepository.save(cart));
    }

    @Transactional
    public void clearCart() {
        Cart cart = getOrCreateCart();
        cart.getItems().clear();
        cart.setRestaurant(null);
        cartRepository.save(cart);
    }

    private Cart getOrCreateCart() {
        User user = currentUserService.getCurrentUser();
        return cartRepository.findByUserId(user.getId())
                .orElseGet(() -> cartRepository.save(new Cart(user)));
    }
}
