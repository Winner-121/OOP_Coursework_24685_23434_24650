package crepe.order;

import crepe.exception.BusinessRuleException;
import crepe.payment.Payment;
import crepe.payment.PaymentMethodType;
import crepe.payment.PaymentStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** An order with its order and payment status. */
public class Order {
    private final String orderId;
    private final LocalDateTime createdAt;
    private final List<OrderItem> items;
    private final int discount;
    private final PaymentMethodType paymentMethod;
    private OrderStatus status;
    private PaymentStatus paymentStatus;
    private final List<Payment> payments;

    public Order(String orderId, LocalDateTime createdAt, List<OrderItem> items,
                 int discount, PaymentMethodType method) {
        this(orderId, createdAt, items, discount, method,
                OrderStatus.DRAFT, PaymentStatus.UNPAID, List.of());
    }

    public Order(String orderId, LocalDateTime createdAt, List<OrderItem> items,
                 int discount, PaymentMethodType method,
                 OrderStatus status, PaymentStatus paymentStatus, List<Payment> payments) {
        if (orderId == null || orderId.isBlank()) {
            throw new BusinessRuleException("Order ID cannot be blank.");
        }
        if (createdAt == null) {
            throw new BusinessRuleException("Order creation timestamp cannot be null.");
        }
        if (items == null || items.isEmpty()) {
            throw new BusinessRuleException("Order must contain at least one item.");
        }
        if (discount < 0) {
            throw new BusinessRuleException("Discount cannot be negative.");
        }
        if (method == null || status == null || paymentStatus == null) {
            throw new BusinessRuleException("Payment method, order status, and payment status cannot be null.");
        }
        this.orderId = orderId;
        this.createdAt = createdAt;
        this.items = List.copyOf(items);
        this.discount = discount;
        this.paymentMethod = method;
        this.status = status;
        this.paymentStatus = paymentStatus;
        this.payments = new ArrayList<>(payments == null ? List.of() : payments);
    }

    public String getOrderId() {
        return orderId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public int getDiscount() {
        return discount;
    }

    public PaymentMethodType getPaymentMethod() {
        return paymentMethod;
    }

    public List<Payment> getPayments() {
        return Collections.unmodifiableList(payments);
    }

    public int getSubtotal() {
        int sum = 0;
        for (OrderItem item : items) {
            sum += item.getPrice();
        }
        return sum;
    }

    public int getTotal() {
        return Math.max(0, getSubtotal() - discount);
    }

    public void submit(boolean paymentDueNow) {
        if (status != OrderStatus.DRAFT) {
            throw new BusinessRuleException("Only draft orders can be submitted.");
        }
        if (paymentDueNow) {
            this.status = OrderStatus.PENDING_PAYMENT;
            this.paymentStatus = PaymentStatus.PENDING;
        } else {
            this.status = OrderStatus.CONFIRMED;
            this.paymentStatus = PaymentStatus.UNPAID;
        }
    }

    public void applyPayment(Payment p) {
        if (p == null) {
            throw new BusinessRuleException("Payment cannot be null.");
        }
        if (status == OrderStatus.CANCELLED || status == OrderStatus.COMPLETED) {
            throw new BusinessRuleException("Payment cannot be applied to an order with the status " + status.getLabel() + ".");
        }
        payments.add(p);
        if (p.isSuccessful()) {
            this.paymentStatus = PaymentStatus.PAID;
            this.status = OrderStatus.CONFIRMED;
        } else if (p.getOutcome() == PaymentStatus.FAILED) {
            this.paymentStatus = PaymentStatus.FAILED;
            this.status = OrderStatus.PENDING_PAYMENT;
        }
    }

    public void confirmPickup() {
        if (status != OrderStatus.CONFIRMED) {
            throw new BusinessRuleException("Only confirmed orders can be picked up.");
        }
        if (paymentStatus != PaymentStatus.PAID) {
            throw new BusinessRuleException("Order must be paid before confirming pickup.");
        }
        this.status = OrderStatus.COMPLETED;
    }

    public boolean canBeCancelled() {
        return status == OrderStatus.DRAFT
                || status == OrderStatus.PENDING_PAYMENT
                || status == OrderStatus.CONFIRMED;
    }

    public boolean requiresRefund() {
        return paymentStatus == PaymentStatus.PAID;
    }

    public void cancel() {
        if (!canBeCancelled()) {
            throw new BusinessRuleException("Order " + orderId + " cannot be cancelled. Its status is " + status.getLabel() + ".");
        }
        this.status = OrderStatus.CANCELLED;
    }

    public void applyRefund(Payment p) {
        if (p == null || p.getOutcome() != PaymentStatus.REFUNDED) {
            throw new BusinessRuleException("A refund payment must have the outcome " + PaymentStatus.REFUNDED.getLabel() + ".");
        }
        if (status != OrderStatus.CANCELLED) {
            throw new BusinessRuleException("Refund can only be applied to a cancelled order.");
        }
        if (paymentStatus != PaymentStatus.PAID) {
            throw new BusinessRuleException("Order has no paid transaction to refund.");
        }
        payments.add(p);
        this.paymentStatus = PaymentStatus.REFUNDED;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }
}
