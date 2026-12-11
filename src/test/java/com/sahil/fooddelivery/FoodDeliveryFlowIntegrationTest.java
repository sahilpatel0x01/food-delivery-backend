package com.sahil.fooddelivery;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end test of the food-delivery flow against an in-memory H2 database:
 * an owner sets up a restaurant and menu, a customer orders, and the owner
 * advances the order through its lifecycle.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FoodDeliveryFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String register(String name, String email, String password, String role) throws Exception {
        String body = """
                {"name":"%s","email":"%s","password":"%s"%s}
                """.formatted(name, email, password,
                role == null ? "" : ",\"role\":\"" + role + "\"");
        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("token").asText();
    }

    @Test
    void ownerRoleIsAssignedOnRegistration() throws Exception {
        String body = """
                {"name":"Owner","email":"owner-role@example.com","password":"secret123","role":"RESTAURANT_OWNER"}
                """;
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("RESTAURANT_OWNER"));
    }

    @Test
    void adminCannotBeSelfRegistered() throws Exception {
        String body = """
                {"name":"X","email":"wannabe-admin@example.com","password":"secret123","role":"ADMIN"}
                """;
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void customerCannotCreateRestaurant() throws Exception {
        String custToken = register("Cust", "cust-no-rest@example.com", "secret123", null);
        mockMvc.perform(post("/api/restaurants")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Sneaky","address":"nowhere"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void fullOrderingFlow() throws Exception {
        // Owner sets up a restaurant and a menu item.
        String ownerToken = register("Anita", "anita-owner@example.com", "secret123", "RESTAURANT_OWNER");

        String restResponse = mockMvc.perform(post("/api/restaurants")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Anita's Kitchen","cuisine":"North Indian","address":"MG Road, Pune","phone":"1234567890"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long restaurantId = objectMapper.readTree(restResponse).get("id").asLong();

        String menuResponse = mockMvc.perform(post("/api/restaurants/" + restaurantId + "/menu")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Paneer Tikka","description":"Grilled cottage cheese","price":250.00}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.available").value(true))
                .andReturn().getResponse().getContentAsString();
        long menuItemId = objectMapper.readTree(menuResponse).get("id").asLong();

        // Menu is publicly readable.
        mockMvc.perform(get("/api/restaurants/" + restaurantId + "/menu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Customer registers, adds to cart, and orders.
        String custToken = register("Dev", "dev-cust@example.com", "secret123", null);

        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"menuItemId":%d,"quantity":3}
                                """.formatted(menuItemId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.restaurantId").value((int) restaurantId))
                .andExpect(jsonPath("$.total").value(750.00));

        String orderResponse = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"deliveryAddress":"Flat 4B, Koregaon Park, Pune"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andExpect(jsonPath("$.totalAmount").value(750.00))
                .andReturn().getResponse().getContentAsString();
        long orderId = objectMapper.readTree(orderResponse).get("id").asLong();

        // Owner advances the order status.
        mockMvc.perform(put("/api/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"ACCEPTED"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        // A different owner must not be able to touch this order.
        String otherOwner = register("Raj", "raj-owner@example.com", "secret123", "RESTAURANT_OWNER");
        mockMvc.perform(put("/api/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + otherOwner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"CANCELLED"}
                                """))
                .andExpect(status().isForbidden());

        // Customer sees the order (still ACCEPTED, not cancelled).
        mockMvc.perform(get("/api/orders").header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("ACCEPTED"));
    }

    @Test
    void unauthenticatedOrderingIsRejected() throws Exception {
        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isForbidden());
    }
}
