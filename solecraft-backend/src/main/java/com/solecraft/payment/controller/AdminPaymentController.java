package com.solecraft.payment.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

import com.solecraft.common.dto.PagedResponse;
import com.solecraft.payment.dto.PaymentResponse;
import com.solecraft.payment.dto.RefundPaymentRequest;
import com.solecraft.payment.entity.PaymentStatus;
import com.solecraft.payment.service.PaymentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/admin/payments")
@RequiredArgsConstructor
public class AdminPaymentController {

    private final PaymentService paymentService;

    @GetMapping
    public PagedResponse<PaymentResponse> getAllPayments(
            @RequestParam(required = false) PaymentStatus status,
            @PageableDefault(size = 12, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        return paymentService.getAllPayments(status, pageable);
    }

    @PostMapping("/{paymentId}/refund")
    public PaymentResponse refundPayment(
            @PathVariable Long paymentId,
            @Valid @RequestBody RefundPaymentRequest request) {

        return paymentService.refundPayment(paymentId, request);
    }
}
