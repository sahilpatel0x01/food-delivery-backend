package com.sahil.fooddelivery.controller;

import com.sahil.fooddelivery.dto.*;
import com.sahil.fooddelivery.service.MenuService;
import com.sahil.fooddelivery.service.OrderService;
import com.sahil.fooddelivery.service.RestaurantService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/restaurants")
public class RestaurantController {

    private final RestaurantService restaurantService;
    private final MenuService menuService;
    private final OrderService orderService;

    public RestaurantController(RestaurantService restaurantService,
                                MenuService menuService,
                                OrderService orderService) {
        this.restaurantService = restaurantService;
        this.menuService = menuService;
        this.orderService = orderService;
    }

    // --- Public browsing ---

    @GetMapping
    public Page<RestaurantResponse> list(@RequestParam(required = false) String search,
                                         @PageableDefault(size = 20) Pageable pageable) {
        return restaurantService.findAll(search, pageable);
    }

    @GetMapping("/{id}")
    public RestaurantResponse get(@PathVariable Long id) {
        return restaurantService.findById(id);
    }

    @GetMapping("/{id}/menu")
    public List<MenuItemResponse> menu(@PathVariable Long id) {
        return menuService.listForRestaurant(id);
    }

    // --- Restaurant owner / admin management ---

    @PostMapping
    @PreAuthorize("hasAnyRole('RESTAURANT_OWNER','ADMIN')")
    public ResponseEntity<RestaurantResponse> create(@Valid @RequestBody RestaurantRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(restaurantService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RESTAURANT_OWNER','ADMIN')")
    public RestaurantResponse update(@PathVariable Long id, @Valid @RequestBody RestaurantRequest request) {
        return restaurantService.update(id, request);
    }

    @PutMapping("/{id}/open")
    @PreAuthorize("hasAnyRole('RESTAURANT_OWNER','ADMIN')")
    public RestaurantResponse setOpen(@PathVariable Long id, @RequestParam boolean open) {
        return restaurantService.setOpen(id, open);
    }

    @PostMapping("/{id}/menu")
    @PreAuthorize("hasAnyRole('RESTAURANT_OWNER','ADMIN')")
    public ResponseEntity<MenuItemResponse> addMenuItem(@PathVariable Long id,
                                                        @Valid @RequestBody MenuItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(menuService.addItem(id, request));
    }

    @GetMapping("/{id}/orders")
    @PreAuthorize("hasAnyRole('RESTAURANT_OWNER','ADMIN')")
    public List<OrderResponse> restaurantOrders(@PathVariable Long id) {
        return orderService.restaurantOrders(id);
    }
}
