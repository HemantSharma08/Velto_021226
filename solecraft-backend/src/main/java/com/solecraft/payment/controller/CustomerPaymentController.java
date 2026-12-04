package com.solecraft.payment.controller;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.solecraft.common.dto.PagedResponse;
import com.solecraft.payment.dto.InitiatePaymentRequest;
import com.solecraft.payment.dto.PaymentResponse;
import com.solecraft.payment.dto.VerifyPaymentRequest;
import com.solecraft.payment.service.PaymentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/customer/payments")
@RequiredArgsConstructor
public class CustomerPaymentController {

    private final PaymentService paymentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse initiatePayment(@Valid @RequestBody InitiatePaymentRequest request) {
        return paymentService.initiatePayment(request);
    }

    @PostMapping("/verify")
    public PaymentResponse verifyPayment(@Valid @RequestBody VerifyPaymentRequest request) {
        return paymentService.verifyPayment(request);
    }

    @GetMapping
    public PagedResponse<PaymentResponse> getMyPayments(
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        return paymentService.getMyPayments(pageable);
    }

    @GetMapping("/{paymentId}")
    public PaymentResponse getPaymentById(@PathVariable Long paymentId) {
        return paymentService.getMyPaymentById(paymentId);
    }

    @GetMapping("/order/{orderId}")
    public List<PaymentResponse> getPaymentsByOrder(@PathVariable Long orderId) {
        return paymentService.getMyOrderPayments(orderId);
    }
}
