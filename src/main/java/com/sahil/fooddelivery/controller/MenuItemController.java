package com.sahil.fooddelivery.controller;

import com.sahil.fooddelivery.dto.MenuItemRequest;
import com.sahil.fooddelivery.dto.MenuItemResponse;
import com.sahil.fooddelivery.service.MenuService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/menu-items")
public class MenuItemController {

    private final MenuService menuService;

    public MenuItemController(MenuService menuService) {
        this.menuService = menuService;
    }

    @PutMapping("/{itemId}")
    @PreAuthorize("hasAnyRole('RESTAURANT_OWNER','ADMIN')")
    public MenuItemResponse update(@PathVariable Long itemId, @Valid @RequestBody MenuItemRequest request) {
        return menuService.updateItem(itemId, request);
    }

    @DeleteMapping("/{itemId}")
    @PreAuthorize("hasAnyRole('RESTAURANT_OWNER','ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long itemId) {
        menuService.deleteItem(itemId);
        return ResponseEntity.noContent().build();
    }
}
