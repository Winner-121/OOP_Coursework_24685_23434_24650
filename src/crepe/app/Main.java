package crepe.app;

import crepe.cart.Cart;
import crepe.exception.PersistenceException;
import crepe.notification.ConsoleNotification;
import crepe.notification.Notification;
import crepe.order.OrderHistory;
import crepe.order.OrderService;
import crepe.payment.CardPayment;
import crepe.payment.CashOnPickup;
import crepe.payment.PaymentMethod;
import crepe.payment.PaymentMethodType;
import crepe.payment.RefundService;
import crepe.persistence.JsonOrderRepository;
import crepe.product.MenuCatalog;

import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/** Starts the app. */
public class Main {
    public static void main(String[] args) {
        MenuCatalog catalog = MenuCatalog.createDefault();
        Cart cart = new Cart();
        Notification notification = new ConsoleNotification();

        JsonOrderRepository repository = new JsonOrderRepository(Path.of("orders.json"));
        OrderHistory history = new OrderHistory(repository);
        try {
            history.load();
        } catch (PersistenceException e) {
            notification.send("Warning: " + e.getMessage());
        }

        Map<PaymentMethodType, PaymentMethod> paymentMethods = new EnumMap<>(PaymentMethodType.class);
        paymentMethods.put(PaymentMethodType.CARD, new CardPayment(0.85, new Random()));
        paymentMethods.put(PaymentMethodType.CASH_ON_PICKUP, new CashOnPickup());

        RefundService refundService = new RefundService();
        OrderService orderService = new OrderService(history, paymentMethods, refundService, notification);
        InputHandler inputHandler = new InputHandler();

        CrepeOrderingSystem system = new CrepeOrderingSystem(
                catalog,
                cart,
                orderService,
                notification,
                inputHandler
        );
        system.run();
    }
}
