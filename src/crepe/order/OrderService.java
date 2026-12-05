package crepe.order;

import crepe.cart.Cart;
import crepe.cart.CartItem;
import crepe.exception.BusinessRuleException;
import crepe.exception.PersistenceException;
import crepe.notification.Notification;
import crepe.payment.Payment;
import crepe.payment.PaymentMethod;
import crepe.payment.PaymentMethodType;
import crepe.payment.PaymentStatus;
import crepe.payment.RefundService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Checkout, payment, pickup, cancellation and refunds. */
public class OrderService {
    private final OrderHistory history;
    private final Map<PaymentMethodType, PaymentMethod> paymentMethods;
    private final RefundService refundService;
    private final Notification notification;

    public OrderService(OrderHistory history,
                        Map<PaymentMethodType, PaymentMethod> paymentMethods,
                        RefundService refundService,
                        Notification notification) {
        if (history == null || paymentMethods == null || refundService == null || notification == null) {
            throw new BusinessRuleException("OrderService dependencies cannot be null.");
        }
        this.history = history;
        this.paymentMethods = new EnumMap<>(paymentMethods);
        this.refundService = refundService;
        this.notification = notification;
    }

    public Order checkout(Cart cart, PaymentMethodType type) {
        if (cart == null || cart.isEmpty()) {
            throw new BusinessRuleException("Your cart is empty. Please add at least one crepe before checkout.");
        }
        PaymentMethod method = requirePaymentMethod(type);

        List<OrderItem> orderItems = new ArrayList<>();
        for (CartItem cartItem : cart.getItems()) {
            orderItems.add(OrderItem.snapshotOf(cartItem.getComponent()));
        }

        int discount = cart.getDiscount();
        Order order = new Order(
                history.nextOrderId(),
                LocalDateTime.now(),
                orderItems,
                discount,
                type
        );

        order.submit(method.isPaidAtCheckout());
        if (method.isPaidAtCheckout()) {
            Payment payment = method.pay(order.getTotal());
            order.applyPayment(payment);
            if (payment.isSuccessful()) {
                notification.send("Order " + order.getOrderId()
                        + " confirmed and paid by card (" + order.getTotal() + " UZS).");
            } else {
                notification.send("Card payment failed for order " + order.getOrderId()
                        + ". Status: " + order.getStatus().getLabel()
                        + ". You can retry the payment or cancel the order.");
            }
        } else {
            notification.send("Order " + order.getOrderId()
                    + " confirmed! Please pay " + order.getTotal() + " UZS in cash at pickup.");
        }

        cart.completeCheckout();
        persist(order, () -> history.add(order));
        return order;
    }

    public Order retryPayment(String orderId) {
        Order order = requireOrder(orderId);
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new BusinessRuleException("Payment can only be retried for orders with the status "
                    + OrderStatus.PENDING_PAYMENT.getLabel() + ".");
        }
        PaymentMethod card = requirePaymentMethod(PaymentMethodType.CARD);
        Payment payment = card.pay(order.getTotal());
        order.applyPayment(payment);
        persist(order, () -> history.update(order));

        if (payment.isSuccessful()) {
            notification.send("Retry succeeded! Order " + order.getOrderId()
                    + " is now " + order.getStatus().getLabel() + " and " + order.getPaymentStatus().getLabel()
                    + " (" + order.getTotal() + " UZS).");
        } else {
            notification.send("Card payment retry failed for order " + order.getOrderId()
                    + ". The status is still " + order.getStatus().getLabel() + ".");
        }
        return order;
    }

    public Order payCashAtPickup(String orderId) {
        Order order = requireOrder(orderId);
        if (order.getStatus() != OrderStatus.CONFIRMED) {
            throw new BusinessRuleException("Cash can only be collected for orders with the status "
                    + OrderStatus.CONFIRMED.getLabel() + ".");
        }
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new BusinessRuleException("Order " + orderId + " is already paid.");
        }
        PaymentMethod cash = requirePaymentMethod(PaymentMethodType.CASH_ON_PICKUP);
        Payment payment = cash.pay(order.getTotal());
        order.applyPayment(payment);
        persist(order, () -> history.update(order));

        notification.send("Cash payment received for order " + order.getOrderId()
                + " (" + order.getTotal() + " UZS). Ready for pickup confirmation.");
        return order;
    }

    public Order confirmPickup(String orderId) {
        Order order = requireOrder(orderId);
        order.confirmPickup();
        persist(order, () -> history.update(order));

        notification.send("Order " + order.getOrderId() + " has been picked up and is now "
                + order.getStatus().getLabel() + ". Enjoy your crepes!");
        return order;
    }

    public Order cancelOrder(String orderId) {
        Order order = requireOrder(orderId);
        if (!order.canBeCancelled()) {
            throw new BusinessRuleException("Order " + orderId + " cannot be cancelled. Its status is "
                    + order.getStatus().getLabel() + ".");
        }
        boolean needsRefund = order.requiresRefund();
        order.cancel();

        if (needsRefund) {
            Payment paid = findPaidPayment(order);
            Payment refund = refundService.refund(paid, paid.getAmount());
            order.applyRefund(refund);
            notification.send("Order " + order.getOrderId() + " cancelled and "
                    + refund.getAmount() + " UZS refunded.");
        } else {
            notification.send("Order " + order.getOrderId() + " has been cancelled.");
        }

        persist(order, () -> history.update(order));
        return order;
    }

    public OrderHistory getHistory() {
        return history;
    }

    /** A failed save only warns; the order stays in memory. */
    private void persist(Order order, Runnable save) {
        try {
            save.run();
        } catch (PersistenceException e) {
            notification.send("Warning: order " + order.getOrderId()
                    + " could not be saved. It may be missing after you close the application.");
        }
    }

    private Order requireOrder(String orderId) {
        return history.findById(orderId)
                .orElseThrow(() -> new BusinessRuleException("Order not found: " + orderId));
    }

    private PaymentMethod requirePaymentMethod(PaymentMethodType type) {
        if (type == null || !paymentMethods.containsKey(type)) {
            throw new BusinessRuleException("Unsupported payment method: " + (type == null ? "none" : type.getLabel()));
        }
        return paymentMethods.get(type);
    }

    private static Payment findPaidPayment(Order order) {
        List<Payment> payments = order.getPayments();
        for (int i = payments.size() - 1; i >= 0; i--) {
            if (payments.get(i).isSuccessful()) {
                return payments.get(i);
            }
        }
        throw new BusinessRuleException("No completed payment found to refund for order " + order.getOrderId());
    }
}
