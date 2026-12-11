package com.sahil.fooddelivery.service;

import com.sahil.fooddelivery.dto.MenuItemRequest;
import com.sahil.fooddelivery.dto.MenuItemResponse;
import com.sahil.fooddelivery.entity.MenuItem;
import com.sahil.fooddelivery.entity.Restaurant;
import com.sahil.fooddelivery.exception.BadRequestException;
import com.sahil.fooddelivery.exception.ResourceNotFoundException;
import com.sahil.fooddelivery.repository.MenuItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MenuService {

    private final MenuItemRepository menuItemRepository;
    private final RestaurantService restaurantService;

    public MenuService(MenuItemRepository menuItemRepository, RestaurantService restaurantService) {
        this.menuItemRepository = menuItemRepository;
        this.restaurantService = restaurantService;
    }

    public List<MenuItemResponse> listForRestaurant(Long restaurantId) {
        restaurantService.getRestaurant(restaurantId); // 404 if missing
        return menuItemRepository.findByRestaurantId(restaurantId).stream()
                .map(MenuItemResponse::from)
                .toList();
    }

    @Transactional
    public MenuItemResponse addItem(Long restaurantId, MenuItemRequest request) {
        Restaurant restaurant = restaurantService.getRestaurant(restaurantId);
        restaurantService.requireOwnerOrAdmin(restaurant);
        MenuItem item = new MenuItem(
                request.name(),
                request.description(),
                request.price(),
                request.available() == null || request.available(),
                restaurant
        );
        return MenuItemResponse.from(menuItemRepository.save(item));
    }

    @Transactional
    public MenuItemResponse updateItem(Long itemId, MenuItemRequest request) {
        MenuItem item = getItem(itemId);
        restaurantService.requireOwnerOrAdmin(item.getRestaurant());
        item.setName(request.name());
        item.setDescription(request.description());
        item.setPrice(request.price());
        if (request.available() != null) {
            item.setAvailable(request.available());
        }
        return MenuItemResponse.from(menuItemRepository.save(item));
    }

    @Transactional
    public void deleteItem(Long itemId) {
        MenuItem item = getItem(itemId);
        restaurantService.requireOwnerOrAdmin(item.getRestaurant());
        menuItemRepository.delete(item);
    }

    private MenuItem getItem(Long id) {
        return menuItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("MenuItem", id));
    }
}
