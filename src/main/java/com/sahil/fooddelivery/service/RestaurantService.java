package com.sahil.fooddelivery.service;

import com.sahil.fooddelivery.dto.RestaurantRequest;
import com.sahil.fooddelivery.dto.RestaurantResponse;
import com.sahil.fooddelivery.entity.Restaurant;
import com.sahil.fooddelivery.entity.Role;
import com.sahil.fooddelivery.entity.User;
import com.sahil.fooddelivery.exception.ResourceNotFoundException;
import com.sahil.fooddelivery.repository.RestaurantRepository;
import com.sahil.fooddelivery.security.CurrentUserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RestaurantService {

    private final RestaurantRepository restaurantRepository;
    private final CurrentUserService currentUserService;

    public RestaurantService(RestaurantRepository restaurantRepository, CurrentUserService currentUserService) {
        this.restaurantRepository = restaurantRepository;
        this.currentUserService = currentUserService;
    }

    public Page<RestaurantResponse> findAll(String search, Pageable pageable) {
        Page<Restaurant> page = (search != null && !search.isBlank())
                ? restaurantRepository.findByNameContainingIgnoreCase(search, pageable)
                : restaurantRepository.findAll(pageable);
        return page.map(RestaurantResponse::from);
    }

    public RestaurantResponse findById(Long id) {
        return RestaurantResponse.from(getRestaurant(id));
    }

    @Transactional
    public RestaurantResponse create(RestaurantRequest request) {
        User owner = currentUserService.getCurrentUser();
        Restaurant restaurant = new Restaurant(
                request.name(), request.cuisine(), request.address(), request.phone(), owner);
        return RestaurantResponse.from(restaurantRepository.save(restaurant));
    }

    @Transactional
    public RestaurantResponse update(Long id, RestaurantRequest request) {
        Restaurant restaurant = getRestaurant(id);
        requireOwnerOrAdmin(restaurant);
        restaurant.setName(request.name());
        restaurant.setCuisine(request.cuisine());
        restaurant.setAddress(request.address());
        restaurant.setPhone(request.phone());
        return RestaurantResponse.from(restaurantRepository.save(restaurant));
    }

    @Transactional
    public RestaurantResponse setOpen(Long id, boolean open) {
        Restaurant restaurant = getRestaurant(id);
        requireOwnerOrAdmin(restaurant);
        restaurant.setOpen(open);
        return RestaurantResponse.from(restaurantRepository.save(restaurant));
    }

    public Restaurant getRestaurant(Long id) {
        return restaurantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", id));
    }

    /** Throws if the current user is neither the restaurant's owner nor an admin. */
    public void requireOwnerOrAdmin(Restaurant restaurant) {
        User current = currentUserService.getCurrentUser();
        boolean isAdmin = current.getRole() == Role.ADMIN;
        boolean isOwner = restaurant.getOwner().getId().equals(current.getId());
        if (!isAdmin && !isOwner) {
            throw new AccessDeniedException("You do not manage this restaurant");
        }
    }
}
