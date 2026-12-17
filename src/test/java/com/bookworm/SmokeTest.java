package com.bookworm;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:bw;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"})
class SmokeTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper om;
    @Autowired jakarta.persistence.EntityManager em;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;

    JsonNode json(MvcResult r) throws Exception { return om.readTree(r.getResponse().getContentAsString()); }

    @Test
    void fullFlow() throws Exception {
        // public access
        mvc.perform(get("/api/books")).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(10));
        mvc.perform(get("/api/books?category=romance&minPrice=300&maxPrice=400&search=tides"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/api/cart")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/books/recommendations")).andExpect(status().isUnauthorized());

        // login
        MvcResult login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"test@bookworm.com\",\"password\":\"Password123!\"}"))
                .andExpect(status().isOk()).andReturn();
        String token = "Bearer " + json(login).get("accessToken").asText();
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"test@bookworm.com\",\"password\":\"bad\"}")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users/me").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.giftPoints").value(200));

        // register
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"N\",\"email\":\"n@x.com\",\"password\":\"Password123!\"}")).andExpect(status().isCreated());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"N\",\"email\":\"n@x.com\",\"password\":\"Password123!\"}")).andExpect(status().isConflict());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\",\"email\":\"bad\",\"password\":\"x\"}")).andExpect(status().isBadRequest());

        // book detail + related + recommendations
        String bookId = "b0000000-0000-0000-0000-000000000001";
        mvc.perform(get("/api/books/" + bookId + "?pincode=560100")).andExpect(status().isOk())
                .andExpect(jsonPath("$.authorDetails.bio").exists())
                .andExpect(jsonPath("$.reviews.length()").value(1))
                .andExpect(jsonPath("$.tentativeDeliveryDate").exists());
        mvc.perform(get("/api/books/" + bookId + "?pincode=12")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/books/" + bookId + "/related")).andExpect(status().isOk());
        mvc.perform(get("/api/books/recommendations").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(10));

        // cart + stock check
        mvc.perform(post("/api/cart/items").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookId\":\"b0000000-0000-0000-0000-000000000006\",\"quantity\":19}"))
                .andExpect(status().isConflict()); // stock is 18
        MvcResult cart = mvc.perform(post("/api/cart/items").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookId\":\"" + bookId + "\",\"quantity\":2}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.subtotal").value(698.0)).andReturn();
        String itemId = json(cart).get("items").get(0).get("id").asText();
        mvc.perform(put("/api/cart/items/" + itemId).header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":41}")).andExpect(status().isBadRequest());
        mvc.perform(put("/api/cart/items/" + itemId).header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":3}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(3));

        // addresses
        mvc.perform(get("/api/addresses").header("Authorization", token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(post("/api/addresses").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"A\",\"phone\":\"1\",\"line1\":\"l\",\"city\":\"c\",\"state\":\"s\",\"postalCode\":\"110001\",\"country\":\"India\"}"))
                .andExpect(status().isCreated());

        // checkout with coupon + gift points: subtotal 1047, coupon 10% = 104.70, free shipping, -200 points
        MvcResult order = mvc.perform(post("/api/orders/checkout").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"addressId\":\"22222222-2222-2222-2222-222222222222\",\"couponCode\":\"welcome10\",\"redeemGiftPoints\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.giftPointsRedeemed").value(200))
                .andExpect(jsonPath("$.couponDiscount").value(104.7))
                .andExpect(jsonPath("$.totalAmount").value(742.3))
                .andExpect(jsonPath("$.cancellable").value(true)).andReturn();
        String orderId = json(order).get("id").asText();
        mvc.perform(get("/api/users/me").header("Authorization", token)).andExpect(jsonPath("$.giftPoints").value(0));
        mvc.perform(get("/api/cart").header("Authorization", token)).andExpect(jsonPath("$.items.length()").value(0));
        mvc.perform(post("/api/orders/checkout").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"addressId\":\"22222222-2222-2222-2222-222222222222\"}")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/orders").header("Authorization", token)).andExpect(jsonPath("$.totalElements").value(1));

        // payment: validation, decline (402), idempotent success
        String payBase = "{\"orderId\":\"" + orderId + "\",\"paymentMethod\":\"%s\",\"paymentDetails\":%s}";
        mvc.perform(post("/api/payments/process").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content(String.format(payBase, "UPI", "{\"vpa\":\"nope\"}"))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/payments/process").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content(String.format(payBase, "UPI", "{\"vpa\":\"fail@upi\"}"))).andExpect(status().isPaymentRequired());
        String okBody = String.format(payBase, "CREDIT_CARD",
                "{\"cardNumber\":\"4111111111111111\",\"cardHolderName\":\"T\",\"expiryMonth\":12,\"expiryYear\":2099,\"cvv\":\"123\"}");
        MvcResult pay1 = mvc.perform(post("/api/payments/process").header("Authorization", token)
                .header("Idempotency-Key", "k1").contentType(MediaType.APPLICATION_JSON).content(okBody))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUCCESS")).andReturn();
        MvcResult pay2 = mvc.perform(post("/api/payments/process").header("Authorization", token)
                .header("Idempotency-Key", "k1").contentType(MediaType.APPLICATION_JSON).content(okBody))
                .andExpect(status().isOk()).andReturn();
        org.junit.jupiter.api.Assertions.assertEquals(json(pay1).get("paymentId"), json(pay2).get("paymentId"));
        mvc.perform(post("/api/payments/process").header("Authorization", token).header("Idempotency-Key", "k2")
                .contentType(MediaType.APPLICATION_JSON).content(okBody)).andExpect(status().isConflict());
        // earned points credited: 5% of 742.30 = 37
        mvc.perform(get("/api/users/me").header("Authorization", token)).andExpect(jsonPath("$.giftPoints").value(37));

        // buy-again
        mvc.perform(post("/api/orders/" + orderId + "/buy-again").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.cart.totalItems").value(3));

        // cancel within window restores stock, redeemed points, claws back earned points
        mvc.perform(post("/api/orders/" + orderId + "/cancel").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        mvc.perform(get("/api/users/me").header("Authorization", token)).andExpect(jsonPath("$.giftPoints").value(200));
        mvc.perform(post("/api/orders/" + orderId + "/cancel").header("Authorization", token))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ORDER_NOT_CANCELLABLE"));

        // 48-hour window: backdate a fresh order to 49h ago
        mvc.perform(post("/api/orders/checkout").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"addressId\":\"22222222-2222-2222-2222-222222222222\"}")).andExpect(status().isCreated());
        String o2 = json(mvc.perform(get("/api/orders?status=PENDING").header("Authorization", token)).andReturn())
                .get("content").get(0).get("id").asText();
        jdbc.update("update orders set created_at = created_at - interval '49' hour where id = ?", java.util.UUID.fromString(o2));
        mvc.perform(post("/api/orders/" + o2 + "/cancel").header("Authorization", token))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CANCELLATION_WINDOW_EXPIRED"));
    }
}
