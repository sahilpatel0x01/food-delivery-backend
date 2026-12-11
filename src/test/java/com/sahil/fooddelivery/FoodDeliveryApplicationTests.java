package com.sahil.fooddelivery;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class FoodDeliveryApplicationTests {

    @Test
    void contextLoads() {
        // Verifies the full Spring context (JPA, security, beans) starts cleanly.
    }
}
