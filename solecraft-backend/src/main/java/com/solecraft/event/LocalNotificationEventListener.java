package com.solecraft.event;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class LocalNotificationEventListener {

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handleLowStock(LowStockEvent event) {
        String severity = event.getCurrentStock() == 0 ? "OUT_OF_STOCK" : "LOW_STOCK";
        log.warn(
                "[INVENTORY {} ALERT] Product='{}' (id={}), SKU='{}', Size='{}', Color='{}', CurrentStock={}, Threshold={}",
                severity,
                event.getProductName(),
                event.getProductId(),
                event.getSku(),
                event.getSize(),
                event.getColor(),
                event.getCurrentStock(),
                event.getThreshold()
        );
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handleOrderPlaced(OrderPlacedEvent event) {
        log.info(
                "[ORDER PLACED] OrderNumber={}, Customer={}, Amount={}, PaymentMethod={}",
                event.getOrderNumber(),
                event.getCustomerEmail(),
                event.getTotalAmount(),
                event.getPaymentMethod()
        );
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handleOrderCancelled(OrderCancelledEvent event) {
        log.info(
                "[ORDER CANCELLED] OrderNumber={}, Customer={}, Reason='{}'",
                event.getOrderNumber(),
                event.getCustomerEmail(),
                event.getReason()
        );
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handleOrderStatusChanged(OrderStatusChangedEvent event) {
        log.info(
                "[ORDER STATUS CHANGED] OrderNumber={}, Customer={}, {} -> {}",
                event.getOrderNumber(),
                event.getCustomerEmail(),
                event.getPreviousStatus(),
                event.getNewStatus()
        );
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handlePaymentSuccess(PaymentSuccessfulEvent event) {
        log.info(
                "[PAYMENT SUCCESS] PaymentNumber={}, OrderNumber={}, Customer={}, Amount={}",
                event.getPaymentNumber(),
                event.getOrderNumber(),
                event.getCustomerEmail(),
                event.getAmount()
        );
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handlePaymentFailed(PaymentFailedEvent event) {
        log.warn(
                "[PAYMENT FAILED] PaymentNumber={}, OrderNumber={}, Customer={}, Reason='{}'",
                event.getPaymentNumber(),
                event.getOrderNumber(),
                event.getCustomerEmail(),
                event.getReason()
        );
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handleOrderShipped(OrderShippedEvent event) {
        log.info(
                "[ORDER SHIPPED] OrderNumber={}, TrackingId={}, Provider={}, Customer={}",
                event.getOrderNumber(),
                event.getTrackingId(),
                event.getShippingProvider(),
                event.getCustomerEmail()
        );
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handleOrderDelivered(OrderDeliveredEvent event) {
        log.info(
                "[ORDER DELIVERED] OrderNumber={}, TrackingId={}, Customer={}",
                event.getOrderNumber(),
                event.getTrackingId(),
                event.getCustomerEmail()
        );
    }
}
