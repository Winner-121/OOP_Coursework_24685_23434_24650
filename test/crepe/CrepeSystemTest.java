package crepe;

import crepe.cart.AddAddOnCommand;
import crepe.cart.AddExtraCommand;
import crepe.cart.AddSauceCommand;
import crepe.cart.Cart;
import crepe.cart.CartItem;
import crepe.cart.DiscountCalculator;
import crepe.cart.RemoveAddOnCommand;
import crepe.cart.RemoveExtraCommand;
import crepe.cart.RemoveOptionalIngredientCommand;
import crepe.cart.RemoveSauceCommand;
import crepe.exception.BusinessRuleException;
import crepe.exception.PersistenceException;
import crepe.notification.Notification;
import crepe.order.Order;
import crepe.order.OrderHistory;
import crepe.order.OrderItem;
import crepe.order.OrderService;
import crepe.order.OrderStatus;
import crepe.order.Receipt;
import crepe.payment.CardPayment;
import crepe.payment.CashOnPickup;
import crepe.payment.PaymentMethod;
import crepe.payment.PaymentMethodType;
import crepe.payment.PaymentStatus;
import crepe.payment.RefundService;
import crepe.persistence.JsonOrderRepository;
import crepe.product.CustomCrepe;
import crepe.product.ExtraIngredientDecorator;
import crepe.product.Ingredient;
import crepe.product.IngredientPortion;
import crepe.product.IngredientRole;
import crepe.product.MenuCatalog;
import crepe.product.CrepeBuilder;
import crepe.product.CrepeCategory;
import crepe.product.CrepeComponent;
import crepe.product.CrepeType;
import crepe.product.ReadyMadeCrepe;
import crepe.product.Recipe;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Tests for business rules, patterns, storage and order flows. */
public class CrepeSystemTest {
    private static int passed = 0;

    public static void main(String[] args) throws IOException {
        MenuCatalog catalog = MenuCatalog.createDefault();

        testReadyMadeAndOptionalRemoval(catalog);
        testDecoratorRulesAndChainRemoval(catalog);
        testBuilderValidationAndSuccess(catalog);
        testCommandsAndUndoPerCartItem(catalog);
        testDiscountCalculatorFloorRounding();
        testCardFailureRetryAndRefund(catalog);
        testCashOnPickupLifecycle(catalog);
        testJsonPersistenceCorruptBackupAndReorder(catalog);

        System.out.println("ALL " + passed + " TESTS PASSED.");
    }

    private static void testReadyMadeAndOptionalRemoval(MenuCatalog catalog) {
        Recipe berry = catalog.getRecipe("RM-01");
        ReadyMadeCrepe p = new ReadyMadeCrepe(berry);
        assertEquals(CrepeType.READY_MADE, p.getType(), "ReadyMade type");
        assertEquals(48000, p.getPrice(), "ReadyMade base price");
        assertEquals(6, p.getPortions().size(), "Initial portions include core, optional, fixed sauce");

        Ingredient walnuts = catalog.getIngredient("sweet_walnuts");
        Ingredient strawberry = catalog.getIngredient("sweet_strawberry");

        assertTrue(p.canRemoveOptional(walnuts), "Optional ingredient should be removable");
        assertTrue(!p.canRemoveOptional(strawberry), "Core ingredient should not be removable");
        assertThrows(BusinessRuleException.class, () -> p.removeOptional(strawberry), "Removing core ingredient fails");

        p.removeOptional(walnuts);
        assertEquals(48000, p.getPrice(), "Removing optional ingredient is free");
        assertEquals(5, p.getPortions().size(), "Removed optional disappears from portions");

        p.restoreOptional(walnuts);
        assertEquals(6, p.getPortions().size(), "Restoring optional brings it back");
        passed++;
    }

    private static void testDecoratorRulesAndChainRemoval(MenuCatalog catalog) {
        ReadyMadeCrepe base = new ReadyMadeCrepe(catalog.getRecipe("RM-01"));
        Ingredient banana = catalog.getIngredient("sweet_banana");
        Ingredient oreo = catalog.getIngredient("sweet_oreo");
        Ingredient salmon = catalog.getIngredient("savory_salmon");
        Ingredient maple = catalog.getIngredient("sweet_sauce_maple");

        CrepeComponent d1 = new ExtraIngredientDecorator(base, banana);
        CrepeComponent d2 = new ExtraIngredientDecorator(d1, oreo);

        assertEquals(48000 + 6000 + 6000, d2.getPrice(), "Decorator chain adds extra prices");
        assertTrue(d2.hasExtra(banana) && d2.hasExtra(oreo), "Both extras present");
        assertEquals(2, d2.getExtras().size(), "Extras count is 2");

        // No duplicates
        assertThrows(BusinessRuleException.class, () -> new ExtraIngredientDecorator(d2, banana), "Duplicate extra rejected");
        // Wrong category
        assertThrows(BusinessRuleException.class, () -> new ExtraIngredientDecorator(d2, salmon), "Cross-category extra rejected");
        // No sauce extras
        assertThrows(BusinessRuleException.class, () -> new ExtraIngredientDecorator(d2, maple), "Sauce extra rejected");

        // Remove inner, keep outer
        CrepeComponent withoutBanana = d2.withoutExtra(banana);
        assertTrue(!withoutBanana.hasExtra(banana), "Banana extra removed");
        assertTrue(withoutBanana.hasExtra(oreo), "Oreo extra preserved");
        assertEquals(48000 + 6000, withoutBanana.getPrice(), "Price recomputed after inner removal");
        passed++;
    }

    private static void testBuilderValidationAndSuccess(MenuCatalog catalog) {
        CrepeBuilder builder = new CrepeBuilder();
        builder.selectCategory(CrepeCategory.SAVORY);
        builder.selectBase(catalog.getByoOption(IngredientRole.BASE, "savory_base_classic"));
        builder.selectMainFilling(catalog.getByoOption(IngredientRole.MAIN_FILLING, "savory_chicken"));

        // No add-on or sauce
        assertTrue(!builder.isReady(), "Builder should not be ready with 0 add-ons and 0 sauces");
        assertThrows(BusinessRuleException.class, builder::build, "Build fails without add-on or sauce");

        // Wrong category
        assertThrows(BusinessRuleException.class,
                () -> builder.addAddOn(catalog.getByoOption(IngredientRole.ADD_ON, "sweet_strawberry")),
                "Sweet add-on rejected on savory builder");

        builder.addAddOn(catalog.getByoOption(IngredientRole.ADD_ON, "savory_mozzarella"));
        builder.addAddOn(catalog.getByoOption(IngredientRole.ADD_ON, "savory_mushrooms"));
        builder.addAddOn(catalog.getByoOption(IngredientRole.ADD_ON, "savory_tomatoes"));
        assertThrows(BusinessRuleException.class,
                () -> builder.addAddOn(catalog.getByoOption(IngredientRole.ADD_ON, "savory_spinach")),
                "4th add-on rejected");

        builder.addSauce(catalog.getByoOption(IngredientRole.SAUCE, "savory_sauce_garlic"));
        builder.addSauce(catalog.getByoOption(IngredientRole.SAUCE, "savory_sauce_chipotle"));
        assertThrows(BusinessRuleException.class,
                () -> builder.addSauce(catalog.getByoOption(IngredientRole.SAUCE, "savory_sauce_dill")),
                "3rd sauce rejected");

        builder.addExtra(catalog.getIngredient("savory_bacon"));
        assertTrue(builder.isReady(), "Builder ready");

        int currentPrice = builder.getCurrentPrice();
        CrepeComponent custom = builder.build();
        assertEquals(custom.getPrice(), currentPrice, "Builder current price matches built price");
        assertEquals(0, new CrepeBuilder().getCurrentPrice(), "Empty builder costs nothing");
        assertEquals(CrepeType.CUSTOM, custom.getType(), "Built crepe is CUSTOM");
        int expectedPrice = 18000 + 18000 + 9000 + 8000 + 6000 + 5000 + 5500 + 11000;
        assertEquals(expectedPrice, custom.getPrice(), "Built custom crepe price matches sum");
        passed++;
    }

    private static void testCommandsAndUndoPerCartItem(MenuCatalog catalog) {
        Cart cart = new Cart();
        CartItem rmItem = cart.addCrepe(new ReadyMadeCrepe(catalog.getRecipe("RM-02")));
        Ingredient oreo = catalog.getIngredient("sweet_oreo");
        Ingredient strawberry = catalog.getIngredient("sweet_strawberry");
        Ingredient banana = catalog.getIngredient("sweet_banana");

        rmItem.getHistory().execute(new RemoveOptionalIngredientCommand(rmItem, oreo));
        rmItem.getHistory().execute(new AddExtraCommand(rmItem, strawberry));
        rmItem.getHistory().execute(new AddExtraCommand(rmItem, banana));
        rmItem.getHistory().execute(new RemoveExtraCommand(rmItem, strawberry));

        assertEquals(44000 + 6000, rmItem.getPrice(), "After removing strawberry extra, only banana extra remains");
        assertTrue(rmItem.getComponent().hasExtra(banana), "Banana extra present");
        assertTrue(!rmItem.getComponent().hasExtra(strawberry), "Strawberry extra removed");

        // Undo removal
        rmItem.getHistory().undo();
        assertEquals(44000 + 8000 + 6000, rmItem.getPrice(), "Undo RemoveExtra restores strawberry");
        // Undo banana
        rmItem.getHistory().undo();
        assertEquals(44000 + 8000, rmItem.getPrice(), "Undo AddExtra removes banana");
        // Undo strawberry
        rmItem.getHistory().undo();
        assertEquals(44000, rmItem.getPrice(), "Undo AddExtra removes strawberry");
        // Undo Oreo removal
        rmItem.getHistory().undo();
        assertTrue(!rmItem.getHistory().canUndo(), "Undo stack is empty");

        // Custom crepe commands
        CrepeComponent custom = new CrepeBuilder()
                .selectCategory(CrepeCategory.SWEET)
                .selectBase(catalog.getByoOption(IngredientRole.BASE, "sweet_base_buttermilk"))
                .selectMainFilling(catalog.getByoOption(IngredientRole.MAIN_FILLING, "sweet_nutella"))
                .addAddOn(catalog.getByoOption(IngredientRole.ADD_ON, "sweet_banana"))
                .build();
        CartItem customItem = cart.addCrepe(custom);
        IngredientPortion bananaAddOn = catalog.getByoOption(IngredientRole.ADD_ON, "sweet_banana");
        IngredientPortion mapleSauce = catalog.getByoOption(IngredientRole.SAUCE, "sweet_sauce_maple");

        // Last add-on must stay
        assertThrows(BusinessRuleException.class,
                () -> customItem.getHistory().execute(new RemoveAddOnCommand(customItem, bananaAddOn)),
                "Cannot remove last add-on/sauce");

        customItem.getHistory().execute(new AddSauceCommand(customItem, mapleSauce));
        customItem.getHistory().execute(new RemoveAddOnCommand(customItem, bananaAddOn));
        CustomCrepe cp = (CustomCrepe) customItem.getComponent().getBaseCrepe();
        assertEquals(0, cp.getAddOns().size(), "Add-on removed");
        assertEquals(1, cp.getSauces().size(), "Sauce remains");

        customItem.getHistory().undo();
        assertEquals(1, cp.getAddOns().size(), "Add-on restored at original index");
        customItem.getHistory().execute(new AddAddOnCommand(customItem, catalog.getByoOption(IngredientRole.ADD_ON, "sweet_walnuts")));
        customItem.getHistory().execute(new RemoveSauceCommand(customItem, mapleSauce));
        assertEquals(0, cp.getSauces().size(), "Sauce removed when add-ons remain");
        customItem.getHistory().undo();
        assertEquals(1, cp.getSauces().size(), "Sauce restored on undo");
        passed++;
    }

    private static void testDiscountCalculatorFloorRounding() {
        DiscountCalculator calc = new DiscountCalculator();
        assertEquals(0, calc.calculateDiscount(149999), "Below threshold gets 0 discount");
        assertEquals(15000, calc.calculateDiscount(150000), "Exact threshold gets 10%");
        assertEquals(15005, calc.calculateDiscount(150059), "Floor rounding down to integer UZS");
        assertEquals(150059 - 15005, calc.calculateTotal(150059), "Total equals subtotal minus floored discount");
        passed++;
    }

    private static void testCardFailureRetryAndRefund(MenuCatalog catalog) throws IOException {
        Path tempFile = Files.createTempFile("crepe_test_card_", ".json");
        Files.deleteIfExists(tempFile);
        try {
            List<String> notifications = new ArrayList<>();
            Notification sink = notifications::add;
            OrderHistory history = new OrderHistory(new JsonOrderRepository(tempFile));
            // Fail first, succeed on retry
            Map<PaymentMethodType, PaymentMethod> methods = new EnumMap<>(PaymentMethodType.class);
            methods.put(PaymentMethodType.CARD, new CardPayment(0.0, new Random(1)));
            methods.put(PaymentMethodType.CASH_ON_PICKUP, new CashOnPickup());

            OrderService service = new OrderService(history, methods, new RefundService(), sink);
            Cart cart = new Cart();
            cart.addCrepe(new ReadyMadeCrepe(catalog.getRecipe("RM-04")));
            cart.addCrepe(new ReadyMadeCrepe(catalog.getRecipe("RM-05")));
            cart.addCrepe(new ReadyMadeCrepe(catalog.getRecipe("RM-06"))); // 170,000 - 10% = 153,000

            Order order = service.checkout(cart, PaymentMethodType.CARD);
            assertTrue(cart.isEmpty(), "Cart emptied after checkout");
            assertEquals(OrderStatus.PENDING_PAYMENT, order.getStatus(), "Failed card sets PENDING_PAYMENT");
            assertEquals(PaymentStatus.FAILED, order.getPaymentStatus(), "Failed card sets FAILED payment status");
            assertEquals(17000, order.getDiscount(), "10% discount persisted");
            assertEquals(153000, order.getTotal(), "Discounted total verified");

            methods.put(PaymentMethodType.CARD, new CardPayment(1.0, new Random(1)));
            OrderService retryService = new OrderService(history, methods, new RefundService(), sink);
            Order retried = retryService.retryPayment(order.getOrderId());
            assertEquals(OrderStatus.CONFIRMED, retried.getStatus(), "Retry sets CONFIRMED");
            assertEquals(PaymentStatus.PAID, retried.getPaymentStatus(), "Retry sets PAID");

            // Cancel refunds
            Order cancelled = retryService.cancelOrder(retried.getOrderId());
            assertEquals(OrderStatus.CANCELLED, cancelled.getStatus(), "Cancelled status");
            assertEquals(PaymentStatus.REFUNDED, cancelled.getPaymentStatus(), "Paid order refunded on cancel");
            assertTrue(new Receipt(cancelled, catalog).render().contains("Refunded"), "Receipt shows refund");
            assertTrue(!notifications.isEmpty(), "Notifications sent");
            passed++;
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private static void testCashOnPickupLifecycle(MenuCatalog catalog) throws IOException {
        Path tempFile = Files.createTempFile("crepe_test_cash_", ".json");
        Files.deleteIfExists(tempFile);
        try {
            OrderHistory history = new OrderHistory(new JsonOrderRepository(tempFile));
            Map<PaymentMethodType, PaymentMethod> methods = new EnumMap<>(PaymentMethodType.class);
            methods.put(PaymentMethodType.CARD, new CardPayment(1.0, new Random(1)));
            methods.put(PaymentMethodType.CASH_ON_PICKUP, new CashOnPickup());

            OrderService service = new OrderService(history, methods, new RefundService(), msg -> {});
            Cart cart = new Cart();
            cart.addCrepe(new ReadyMadeCrepe(catalog.getRecipe("RM-01")));

            Order order = service.checkout(cart, PaymentMethodType.CASH_ON_PICKUP);
            assertEquals(OrderStatus.CONFIRMED, order.getStatus(), "Cash order confirmed immediately");
            assertEquals(PaymentStatus.UNPAID, order.getPaymentStatus(), "Cash order starts UNPAID");

            // Unpaid: no pickup
            assertThrows(BusinessRuleException.class, () -> service.confirmPickup(order.getOrderId()), "Pickup requires payment");

            service.payCashAtPickup(order.getOrderId());
            assertEquals(PaymentStatus.PAID, order.getPaymentStatus(), "Paid after cash collection");

            Order completed = service.confirmPickup(order.getOrderId());
            assertEquals(OrderStatus.COMPLETED, completed.getStatus(), "Completed after pickup");
            assertTrue(!completed.canBeCancelled(), "Completed order cannot be cancelled");
            passed++;
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private static void testJsonPersistenceCorruptBackupAndReorder(MenuCatalog catalog) throws IOException {
        Path tempDir = Files.createTempDirectory("crepe_persist_");
        Path jsonFile = tempDir.resolve("orders.json");
        try {
            JsonOrderRepository repo = new JsonOrderRepository(jsonFile);
            OrderHistory history = new OrderHistory(repo);
            Map<PaymentMethodType, PaymentMethod> methods = Map.of(
                    PaymentMethodType.CARD, new CardPayment(1.0, new Random(1)),
                    PaymentMethodType.CASH_ON_PICKUP, new CashOnPickup()
            );
            OrderService service = new OrderService(history, methods, new RefundService(), msg -> {});

            Cart cart = new Cart();
            ReadyMadeCrepe rm = new ReadyMadeCrepe(catalog.getRecipe("RM-01"));
            rm.removeOptional(catalog.getIngredient("sweet_walnuts"));
            CrepeComponent decoratedRm = new ExtraIngredientDecorator(rm, catalog.getIngredient("sweet_banana"));
            cart.addCrepe(decoratedRm);

            CrepeComponent custom = new CrepeBuilder()
                    .selectCategory(CrepeCategory.SWEET)
                    .selectBase(catalog.getByoOption(IngredientRole.BASE, "sweet_base_cocoa"))
                    .selectMainFilling(catalog.getByoOption(IngredientRole.MAIN_FILLING, "sweet_mascarpone"))
                    .addSauce(catalog.getByoOption(IngredientRole.SAUCE, "sweet_sauce_caramel"))
                    .addExtra(catalog.getIngredient("sweet_oreo"))
                    .build();
            cart.addCrepe(custom);

            Order saved = service.checkout(cart, PaymentMethodType.CARD);
            String receipt = new Receipt(saved, catalog).render();
            assertTrue(receipt.contains("Removed ingredients: Toasted Walnuts"), "Receipt names removed ingredient");
            assertTrue(!receipt.contains("sweet_walnuts") && !receipt.contains("READY_MADE"),
                    "Receipt hides internal IDs and enum names");

            // Reload
            OrderHistory reloaded = new OrderHistory(new JsonOrderRepository(jsonFile));
            reloaded.load();
            assertEquals(1, reloaded.getAll().size(), "Reloaded 1 order from JSON");
            Order loadedOrder = reloaded.findById(saved.getOrderId()).orElseThrow();
            assertEquals(saved.getTotal(), loadedOrder.getTotal(), "Total matches after JSON round-trip");

            // Reorder
            OrderItem item0 = loadedOrder.getItems().get(0);
            CrepeComponent rebuilt0 = item0.rebuild(catalog);
            assertTrue(rebuilt0.hasExtra(catalog.getIngredient("sweet_banana")), "Reordered ready-made keeps extra");
            assertEquals(decoratedRm.getPrice(), rebuilt0.getPrice(), "Reordered ready-made price matches catalog");

            OrderItem item1 = loadedOrder.getItems().get(1);
            CrepeComponent rebuilt1 = item1.rebuild(catalog);
            assertTrue(rebuilt1.hasExtra(catalog.getIngredient("sweet_oreo")), "Reordered custom keeps extra");
            assertEquals(custom.getPrice(), rebuilt1.getPrice(), "Reordered custom price matches catalog");

            // Corrupt file is kept
            Files.writeString(jsonFile, "{not valid json", StandardCharsets.UTF_8);
            assertThrows(PersistenceException.class, reloaded::load, "Corrupt JSON throws PersistenceException");
            long backupCount = Files.list(tempDir)
                    .filter(p -> p.getFileName().toString().startsWith("orders.json.corrupt."))
                    .count();
            assertEquals(1L, backupCount, "Corrupt file preserved with .corrupt.<timestamp> backup");
            passed++;
        } finally {
            Files.walk(tempDir)
                    .sorted((a, b) -> b.compareTo(a))
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {
                        }
                    });
        }
    }

    private static void assertTrue(boolean condition, String msg) {
        if (!condition) {
            throw new AssertionError("Assertion failed: " + msg);
        }
    }

    private static void assertEquals(Object expected, Object actual, String msg) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError("Assertion failed (" + msg + "): expected <" + expected + "> but was <" + actual + ">");
        }
    }

    private static void assertThrows(Class<? extends Throwable> type, Runnable action, String msg) {
        try {
            action.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                return;
            }
            throw new AssertionError("Expected " + type.getSimpleName() + " for [" + msg + "] but got " + t.getClass().getSimpleName(), t);
        }
        throw new AssertionError("Expected " + type.getSimpleName() + " for [" + msg + "] but nothing was thrown");
    }
}
