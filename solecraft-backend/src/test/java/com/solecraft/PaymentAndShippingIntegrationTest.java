package com.solecraft;

import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.solecraft.payment.entity.PaymentStatus;
import com.solecraft.payment.provider.PaymentProvider;
import com.solecraft.payment.repository.PaymentRepository;
import com.solecraft.role.entity.RoleName;
import com.solecraft.user.service.UserRoleService;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PaymentAndShippingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PaymentProvider paymentProvider;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private UserRoleService userRoleService;

    private String login(String email, String password) throws Exception {
        String body = """
                {
                  "email": "%s",
                  "password": "%s"
                }
                """.formatted(email, password);

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("accessToken").asText();
    }

    private Long createOnlineOrder(String adminToken, String custToken, String slug, String sku) throws Exception {
        MvcResult catRes = mockMvc.perform(post("/api/v1/admin/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Cat " + slug + "\",\"description\":\"PayShip cat\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long categoryId = objectMapper.readTree(catRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult prodRes = mockMvc.perform(post("/api/v1/admin/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Solecraft Horizon",
                                  "slug": "%s",
                                  "price": 3500.00,
                                  "brand": "Solecraft",
                                  "categoryId": %d,
                                  "variants": [
                                    { "sku": "%s", "size": "9", "color": "Grey", "stockQuantity": 10 }
                                  ]
                                }
                                """.formatted(slug, categoryId, sku)))
                .andExpect(status().isCreated())
                .andReturn();

        Long variantId = objectMapper.readTree(prodRes.getResponse().getContentAsString())
                .get("variants").get(0).get("id").asLong();

        mockMvc.perform(post("/api/v1/customer/cart/items")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variantId\":" + variantId + ",\"quantity\":1}"))
                .andExpect(status().isCreated());

        MvcResult orderRes = mockMvc.perform(post("/api/v1/customer/orders")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "paymentMethod": "ONLINE",
                                  "shippingAddress": {
                                    "fullName": "Neha Kapoor",
                                    "phone": "9811223344",
                                    "addressLine1": "21 Connaught Place",
                                    "city": "New Delhi",
                                    "state": "Delhi",
                                    "postalCode": "110001",
                                    "country": "India"
                                  }
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderStatus").value("PENDING"))
                .andReturn();

        return objectMapper.readTree(orderRes.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void onlinePaymentVerificationFailureAndRefund_shouldWorkEndToEnd() throws Exception {
        String adminToken = login("admin@solecraft.com", "Admin@123");
        String custAToken = login("customer@solecraft.com", "Customer@123");
        userRoleService.createUser("Other Pay Cust", "otherpay.test@solecraft.com", "PayCust@123", RoleName.CUSTOMER);
        String custBToken = login("otherpay.test@solecraft.com", "PayCust@123");

        Long orderId = createOnlineOrder(adminToken, custAToken, "horizon-pay-1", "SC-HRZ-9-GRY");

        // Initiate online payment (amount calculated on backend = 3500.00)
        MvcResult initRes = mockMvc.perform(post("/api/v1/customer/payments")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":" + orderId + ",\"paymentMethod\":\"ONLINE\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(3500.00))
                .andExpect(jsonPath("$.paymentStatus").value("PENDING"))
                .andExpect(jsonPath("$.gatewayOrderId", notNullValue()))
                .andReturn();

        JsonNode initNode = objectMapper.readTree(initRes.getResponse().getContentAsString());
        Long paymentId = initNode.get("id").asLong();
        String gatewayOrderId = initNode.get("gatewayOrderId").asText();

        // Customer B cannot read or verify Customer A's payment -> 403
        mockMvc.perform(get("/api/v1/customer/payments/" + paymentId)
                        .header("Authorization", "Bearer " + custBToken))
                .andExpect(status().isForbidden());

        // Invalid signature -> 400 PAYMENT_ERROR (and PaymentStatus persisted as FAILED!)
        mockMvc.perform(post("/api/v1/customer/payments/verify")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "paymentId": %d,
                                  "gatewayPaymentId": "pay_mock_bad",
                                  "gatewaySignature": "tampered-signature"
                                }
                                """.formatted(paymentId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("PAYMENT_ERROR"));

        assertEquals(PaymentStatus.FAILED, paymentRepository.findById(paymentId).orElseThrow().getPaymentStatus());

        // Valid signature verification -> 200 SUCCESS and order becomes CONFIRMED
        String gatewayPaymentId = "pay_mock_987654";
        String validSignature = paymentProvider.generateSignatureForTest(gatewayOrderId, gatewayPaymentId);

        mockMvc.perform(post("/api/v1/customer/payments/verify")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "paymentId": %d,
                                  "gatewayPaymentId": "%s",
                                  "gatewaySignature": "%s"
                                }
                                """.formatted(paymentId, gatewayPaymentId, validSignature)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("SUCCESS"))
                .andExpect(jsonPath("$.paidAt", notNullValue()));

        mockMvc.perform(get("/api/v1/customer/orders/" + orderId)
                        .header("Authorization", "Bearer " + custAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("CONFIRMED"))
                .andExpect(jsonPath("$.paymentStatus").value("SUCCESS"));

        // Cancel order & Admin processes refund
        mockMvc.perform(post("/api/v1/customer/orders/" + orderId + "/cancel")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Changed mind\"}"))
                .andExpect(status().isOk());

        // Need a fresh paid record scenario or check refund endpoint with pre-cancel SUCCESS:
        // Note: cancelMyOrder already sets order.paymentStatus=REFUNDED; refundPayment requires payment.paymentStatus == SUCCESS
        mockMvc.perform(post("/api/v1/admin/payments/" + paymentId + "/refund")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Customer cancelled order\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("REFUNDED"))
                .andExpect(jsonPath("$.refundedAmount").value(3500.00));
    }

    @Test
    void shippingCreationProgressionAndCustomerTracking_shouldSyncOrderStatus() throws Exception {
        String adminToken = login("admin@solecraft.com", "Admin@123");
        String custAToken = login("customer@solecraft.com", "Customer@123");
        userRoleService.createUser("Other Track Cust", "othertrack.test@solecraft.com", "Track@123", RoleName.CUSTOMER);
        String custBToken = login("othertrack.test@solecraft.com", "Track@123");

        userRoleService.createUser("Order Mgr Ship", "ordship.test@solecraft.com", "OrdShip@123", RoleName.ORDER_MANAGER);
        userRoleService.createUser("Inv Mgr Ship", "invship.test@solecraft.com", "InvShip@123", RoleName.INVENTORY_MANAGER);
        String orderMgrToken = login("ordship.test@solecraft.com", "OrdShip@123");
        String invMgrToken = login("invship.test@solecraft.com", "InvShip@123");

        Long orderId = createOnlineOrder(adminToken, custAToken, "horizon-ship-1", "SC-HRZ-10-BLK");

        // Switch order to COD so it is CONFIRMED
        mockMvc.perform(post("/api/v1/customer/payments")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":" + orderId + ",\"paymentMethod\":\"COD\"}"))
                .andExpect(status().isCreated());

        // INVENTORY_MANAGER blocked from shipment creation -> 403
        mockMvc.perform(post("/api/v1/manager/shipments")
                        .header("Authorization", "Bearer " + invMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":" + orderId + ",\"shippingProvider\":\"Solecraft Express\"}"))
                .andExpect(status().isForbidden());

        // ORDER_MANAGER creates shipment -> 201
        MvcResult shipRes = mockMvc.perform(post("/api/v1/manager/shipments")
                        .header("Authorization", "Bearer " + orderMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "orderId": %d,
                                  "shippingProvider": "Solecraft Express"
                                }
                                """.formatted(orderId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shippingStatus").value("LABEL_CREATED"))
                .andExpect(jsonPath("$.trackingId", notNullValue()))
                .andReturn();

        Long shipmentId = objectMapper.readTree(shipRes.getResponse().getContentAsString()).get("id").asLong();

        // Update shipment -> IN_TRANSIT -> syncs order to SHIPPED
        mockMvc.perform(put("/api/v1/manager/shipments/" + shipmentId)
                        .header("Authorization", "Bearer " + orderMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shippingStatus\":\"IN_TRANSIT\",\"currentLocation\":\"Mumbai Hub\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("SHIPPED"));

        // Update shipment -> OUT_FOR_DELIVERY -> DELIVERED
        mockMvc.perform(put("/api/v1/manager/shipments/" + shipmentId)
                        .header("Authorization", "Bearer " + orderMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shippingStatus\":\"OUT_FOR_DELIVERY\",\"currentLocation\":\"Delhi Hub\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("OUT_FOR_DELIVERY"));

        mockMvc.perform(put("/api/v1/manager/shipments/" + shipmentId)
                        .header("Authorization", "Bearer " + orderMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shippingStatus\":\"DELIVERED\",\"currentLocation\":\"Delivered to customer\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("DELIVERED"))
                .andExpect(jsonPath("$.deliveredAt", notNullValue()));

        // Customer A tracks order -> 200
        mockMvc.perform(get("/api/v1/customer/orders/" + orderId + "/tracking")
                        .header("Authorization", "Bearer " + custAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shipmentCreated").value(true))
                .andExpect(jsonPath("$.orderStatus").value("DELIVERED"))
                .andExpect(jsonPath("$.shipment.shippingStatus").value("DELIVERED"));

        // Customer B cannot track Customer A's order -> 403
        mockMvc.perform(get("/api/v1/customer/orders/" + orderId + "/tracking")
                        .header("Authorization", "Bearer " + custBToken))
                .andExpect(status().isForbidden());
    }
}
