package crepe.app;

import crepe.cart.AddAddOnCommand;
import crepe.cart.AddExtraCommand;
import crepe.cart.AddSauceCommand;
import crepe.cart.Cart;
import crepe.cart.CartItem;
import crepe.cart.CustomizationCommand;
import crepe.cart.RemoveAddOnCommand;
import crepe.cart.RemoveExtraCommand;
import crepe.cart.RemoveOptionalIngredientCommand;
import crepe.cart.RemoveSauceCommand;
import crepe.exception.BusinessRuleException;
import crepe.exception.PersistenceException;
import crepe.notification.Notification;
import crepe.order.Order;
import crepe.order.OrderItem;
import crepe.order.OrderService;
import crepe.order.OrderStatus;
import crepe.order.Receipt;
import crepe.payment.PaymentMethodType;
import crepe.payment.PaymentStatus;
import crepe.product.CustomCrepe;
import crepe.product.Ingredient;
import crepe.product.IngredientPortion;
import crepe.product.IngredientRole;
import crepe.product.MenuCatalog;
import crepe.product.CrepeBuilder;
import crepe.product.CrepeCategory;
import crepe.product.CrepeComponent;
import crepe.product.ReadyMadeCrepe;
import crepe.product.Recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Consumer;

/** Console menus and user flows. */
public class CrepeOrderingSystem {
    private static final String CANCEL_BUILD = "Cancel crepe";

    private final MenuCatalog catalog;
    private final Cart cart;
    private final OrderService orderService;
    private final Notification notification;
    private final InputHandler input;

    public CrepeOrderingSystem(MenuCatalog catalog,
                                 Cart cart,
                                 OrderService orderService,
                                 Notification notification,
                                 InputHandler input) {
        if (catalog == null || cart == null || orderService == null || notification == null || input == null) {
            throw new IllegalArgumentException("System dependencies cannot be null.");
        }
        this.catalog = catalog;
        this.cart = cart;
        this.orderService = orderService;
        this.notification = notification;
        this.input = input;
    }

    public void run() {
        System.out.println("==================================================");
        System.out.println("             WELCOME TO CREPES'HONA               ");
        System.out.println("==================================================");
        System.out.println("Tip: Orders of 150,000 UZS or more receive an automatic 10% discount.");

        boolean running = true;
        while (running) {
            try {
                System.out.println();
                System.out.println("--- Main Menu ---");
                System.out.println("Cart: " + cart.getItems().size() + " item(s), Total: " + cart.getTotal() + " UZS"
                        + " | Active orders: " + orderService.getHistory().getActive().size());

                int choice = input.readChoice("What would you like to do?", List.of(
                        "Order a Ready-Made Crepe",
                        "Build Your Own Crepe (Custom)",
                        "View & Customize Cart",
                        "Checkout & Pay",
                        "Manage Active Orders",
                        "Order History & Reorder",
                        "Exit"
                ));

                switch (choice) {
                    case 0 -> orderReadyMade();
                    case 1 -> buildYourOwn();
                    case 2 -> viewAndManageCart();
                    case 3 -> checkout();
                    case 4 -> manageActiveOrders();
                    case 5 -> showHistory();
                    case 6 -> {
                        System.out.println("Thank you for visiting Crepes'hona. Goodbye!");
                        running = false;
                    }
                    default -> System.out.println("Invalid option.");
                }
            } catch (NoSuchElementException e) {
                System.out.println("\nInput closed. Exiting Crepe Ordering System. Goodbye!");
                running = false;
            } catch (BusinessRuleException | PersistenceException e) {
                System.out.println("Notice: " + e.getMessage());
            } catch (Exception e) {
                System.out.println("An unexpected error occurred: " + e.getMessage());
            }
        }
    }

    private void orderReadyMade() {
        List<Recipe> recipes = catalog.getRecipes();
        List<String> options = new ArrayList<>();
        for (Recipe r : recipes) {
            options.add(r.getName() + " [" + r.getCategory().getLabel() + "] - " + r.getBasePrice() + " UZS");
        }
        options.add("Back to Main Menu");

        int choice = input.readChoice("\n--- Ready-Made Crepe Menu ---", options);
        if (choice == recipes.size()) {
            return;
        }

        Recipe selected = recipes.get(choice);
        CrepeComponent crepe = new ReadyMadeCrepe(selected);
        CartItem item = cart.addCrepe(crepe);
        notification.send("Added '" + crepe.getName() + "' (" + item.getPrice() + " UZS) to cart as "
                + item.getId() + ". Cart total: " + cart.getTotal() + " UZS.");

        if (input.confirm("Would you like to customize this crepe now?")) {
            customiseItem(item);
        }
    }

    private void buildYourOwn() {
        System.out.println("\n--- Build Your Own Crepe ---");
        CrepeBuilder builder = new CrepeBuilder();

        int catChoice = input.readChoice("Step 1: Choose a crepe category:", List.of(
                CrepeCategory.SWEET.getLabel(),
                CrepeCategory.SAVORY.getLabel(),
                CANCEL_BUILD
        ));
        if (catChoice == 2) {
            notifyBuildCancelled();
            return;
        }
        CrepeCategory category = (catChoice == 0) ? CrepeCategory.SWEET : CrepeCategory.SAVORY;
        builder.selectCategory(category);
        notifySelection(category.getLabel(), builder);

        List<IngredientPortion> bases = catalog.getByoOptions(IngredientRole.BASE, category);
        IngredientPortion base = selectOnePortion("Step 2: Choose 1 crepe base:", bases);
        if (base == null) {
            notifyBuildCancelled();
            return;
        }
        builder.selectBase(base);
        notifySelection(base.getIngredient().getName(), builder);

        List<IngredientPortion> fillings = catalog.getByoOptions(IngredientRole.MAIN_FILLING, category);
        IngredientPortion filling = selectOnePortion("Step 3: Choose 1 main filling:", fillings);
        if (filling == null) {
            notifyBuildCancelled();
            return;
        }
        builder.selectMainFilling(filling);
        notifySelection(filling.getIngredient().getName(), builder);

        boolean continued = selectMultiplePortions(
                "Step 4: Choose up to " + CrepeBuilder.MAX_ADD_ONS + " add-ons:",
                catalog.getByoOptions(IngredientRole.ADD_ON, category),
                CrepeBuilder.MAX_ADD_ONS,
                builder,
                builder::addAddOn
        );
        if (!continued) {
            notifyBuildCancelled();
            return;
        }

        // At least one add-on or sauce is required
        List<IngredientPortion> sauceOptions = catalog.getByoOptions(IngredientRole.SAUCE, category);
        while (true) {
            continued = selectMultiplePortions(
                    "Step 5: Choose up to " + CrepeBuilder.MAX_SAUCES
                            + " sauces (at least 1 add-on or sauce is required):",
                    sauceOptions,
                    CrepeBuilder.MAX_SAUCES,
                    builder,
                    builder::addSauce
            );
            if (!continued) {
                notifyBuildCancelled();
                return;
            }
            if (builder.isReady()) {
                break;
            }
            System.out.println("Please choose at least one sauce, as you have not selected any add-ons.");
        }

        List<Ingredient> extraOptions = catalog.getExtraOptions(category);
        if (!extraOptions.isEmpty() && input.confirm("Would you like to add any extra toppings?")
                && !selectExtrasForBuilder(builder, extraOptions)) {
            notifyBuildCancelled();
            return;
        }

        CrepeComponent custom = builder.build();

        System.out.println("\n--- Your Crepe ---");
        System.out.println(custom.getName());
        printPortions(custom);
        System.out.println("Total price: " + custom.getPrice() + " UZS");
        if (input.readChoice("Would you like to add this crepe to your cart?",
                List.of("Add to cart", CANCEL_BUILD)) == 1) {
            notifyBuildCancelled();
            return;
        }

        CartItem item = cart.addCrepe(custom);
        notification.send("Built and added '" + custom.getName() + "' (" + item.getPrice() + " UZS) to cart as "
                + item.getId() + ". Cart total: " + cart.getTotal() + " UZS.");
    }

    private void viewAndManageCart() {
        while (true) {
            System.out.println("\n--- Your Shopping Cart ---");
            if (cart.isEmpty()) {
                System.out.println("Your cart is currently empty.");
                return;
            }

            List<CartItem> items = cart.getItems();
            for (int i = 0; i < items.size(); i++) {
                CartItem item = items.get(i);
                printCartItemSummary(i + 1, item);
            }
            System.out.println("Subtotal : " + cart.getSubtotal() + " UZS");
            if (cart.getDiscount() > 0) {
                System.out.println("Discount : -" + cart.getDiscount() + " UZS (10% off orders of 150,000 UZS or more)");
            }
            System.out.println("Total    : " + cart.getTotal() + " UZS");

            int action = input.readChoice("Cart options:", List.of(
                    "Customize an item",
                    "Remove an item from cart",
                    "Proceed to checkout",
                    "Back to Main Menu"
            ));

            switch (action) {
                case 0 -> {
                    CartItem selected = pickCartItem("Select item to customize:");
                    if (selected != null) {
                        customiseItem(selected);
                    }
                }
                case 1 -> {
                    CartItem selected = pickCartItem("Select item to remove:");
                    if (selected != null) {
                        cart.removeItem(selected.getId());
                        notification.send("Removed " + selected.getId() + " from cart. Cart total: " + cart.getTotal() + " UZS.");
                    }
                }
                case 2 -> {
                    checkout();
                    return;
                }
                case 3 -> {
                    return;
                }
                default -> { }
            }
        }
    }

    private void customiseItem(CartItem item) {
        while (true) {
            if (item.isLocked()) {
                System.out.println("This item is locked and can no longer be customized.");
                return;
            }
            CrepeComponent comp = item.getComponent();
            System.out.println("\n--- Customizing " + item.getId() + ": " + comp.getName() + " ---");
            printCartItemSummary(0, item);
            System.out.println("Undo history steps available: " + item.getHistory().getHistorySize());

            List<String> options = new ArrayList<>();
            boolean isReadyMade = comp.getBaseCrepe() instanceof ReadyMadeCrepe;
            if (isReadyMade) {
                options.add("Remove an optional ingredient (free)");
            } else {
                options.add("Add an add-on");
                options.add("Remove an add-on");
                options.add("Add a sauce");
                options.add("Remove a sauce");
            }
            options.add("Add an extra ingredient");
            options.add("Remove an extra ingredient");
            options.add("Undo last customization");
            options.add("Done customizing");

            int choice = input.readChoice("Choose customization action:", options);
            try {
                if (isReadyMade) {
                    switch (choice) {
                        case 0 -> handleRemoveOptional(item);
                        case 1 -> handleAddExtra(item);
                        case 2 -> handleRemoveExtra(item);
                        case 3 -> undoLastChange(item);
                        case 4 -> {
                            return;
                        }
                        default -> { }
                    }
                } else {
                    switch (choice) {
                        case 0 -> handleAddAddOn(item);
                        case 1 -> handleRemoveAddOn(item);
                        case 2 -> handleAddSauce(item);
                        case 3 -> handleRemoveSauce(item);
                        case 4 -> handleAddExtra(item);
                        case 5 -> handleRemoveExtra(item);
                        case 6 -> undoLastChange(item);
                        case 7 -> {
                            return;
                        }
                        default -> { }
                    }
                }
            } catch (BusinessRuleException e) {
                System.out.println("Cannot apply customization: " + e.getMessage());
            }
        }
    }

    private void undoLastChange(CartItem item) {
        CustomizationCommand undone = item.getHistory().undo();
        notification.send("Undid [" + undone.getDescription() + "] on " + item.getId()
                + ". Updated item price: " + item.getPrice() + " UZS | Cart total: " + cart.getTotal() + " UZS.");
    }

    private void checkout() {
        if (cart.isEmpty()) {
            System.out.println("Your cart is empty. Add at least one crepe before checking out.");
            return;
        }
        System.out.println("\n--- Checkout ---");
        System.out.println("Items    : " + cart.getItems().size());
        System.out.println("Subtotal : " + cart.getSubtotal() + " UZS");
        if (cart.getDiscount() > 0) {
            System.out.println("Discount : -" + cart.getDiscount() + " UZS (10% off)");
        }
        System.out.println("Total    : " + cart.getTotal() + " UZS");

        int payChoice = input.readChoice("Select payment method:", List.of(
                "Card Payment (simulated online payment)",
                "Cash on Pickup",
                "Cancel Checkout"
        ));
        if (payChoice == 2) {
            return;
        }

        PaymentMethodType methodType = (payChoice == 0) ? PaymentMethodType.CARD : PaymentMethodType.CASH_ON_PICKUP;
        Order order = orderService.checkout(cart, methodType);
        System.out.println();
        System.out.println(new Receipt(order, catalog).render());

        if (order.getStatus() == OrderStatus.PENDING_PAYMENT && input.confirm("Would you like to retry or cancel this order now?")) {
            manageOrder(order);
        }
    }

    private void manageActiveOrders() {
        List<Order> active = orderService.getHistory().getActive();
        if (active.isEmpty()) {
            System.out.println("\nThere are no active orders.");
            return;
        }
        List<String> options = new ArrayList<>();
        for (Order o : active) {
            options.add(formatOrderSummary(o));
        }
        options.add("Back to Main Menu");

        int choice = input.readChoice("\n--- Active Orders ---", options);
        if (choice == active.size()) {
            return;
        }
        manageOrder(active.get(choice));
    }

    private void manageOrder(Order order) {
        while (true) {
            System.out.println("\n--- Manage Order " + order.getOrderId() + " ---");
            System.out.println("Status: " + order.getStatus().getLabel()
                    + " | Payment: " + order.getPaymentStatus().getLabel()
                    + " (" + order.getPaymentMethod().getLabel() + ")"
                    + " | Total: " + order.getTotal() + " UZS");

            List<String> options = new ArrayList<>();
            options.add("View Receipt");
            if (order.getStatus() == OrderStatus.PENDING_PAYMENT) {
                options.add("Retry Card Payment");
            }
            if (order.getStatus() == OrderStatus.CONFIRMED && order.getPaymentStatus() != PaymentStatus.PAID) {
                options.add("Pay Cash at Pickup");
            }
            if (order.getStatus() == OrderStatus.CONFIRMED && order.getPaymentStatus() == PaymentStatus.PAID) {
                options.add("Confirm Pickup (Complete Order)");
            }
            if (order.canBeCancelled()) {
                options.add("Cancel Order" + (order.requiresRefund() ? " & Refund" : ""));
            }
            options.add("Reorder Items into Cart");
            options.add("Back");

            int choice = input.readChoice("Order actions:", options);
            String picked = options.get(choice);

            if (picked.equals("View Receipt")) {
                System.out.println(new Receipt(order, catalog).render());
            } else if (picked.equals("Retry Card Payment")) {
                order = orderService.retryPayment(order.getOrderId());
            } else if (picked.equals("Pay Cash at Pickup")) {
                order = orderService.payCashAtPickup(order.getOrderId());
            } else if (picked.startsWith("Confirm Pickup")) {
                order = orderService.confirmPickup(order.getOrderId());
            } else if (picked.startsWith("Cancel Order")) {
                if (input.confirm("Are you sure you want to cancel order " + order.getOrderId() + "?")) {
                    order = orderService.cancelOrder(order.getOrderId());
                }
            } else if (picked.equals("Reorder Items into Cart")) {
                reorder(order);
            } else if (picked.equals("Back")) {
                return;
            }
        }
    }

    private void reorder(Order order) {
        int added = 0;
        for (OrderItem orderItem : order.getItems()) {
            CrepeComponent rebuilt = orderItem.rebuild(catalog);
            cart.addCrepe(rebuilt);
            added++;
        }
        notification.send("Reordered " + added + " crepe(s) from order " + order.getOrderId()
                + " using current catalog prices. Cart total: " + cart.getTotal() + " UZS.");
    }

    private void showHistory() {
        List<Order> all = orderService.getHistory().getAll();
        if (all.isEmpty()) {
            System.out.println("\nNo order history found yet.");
            return;
        }
        List<String> options = new ArrayList<>();
        for (Order o : all) {
            options.add(formatOrderSummary(o));
        }
        options.add("Back to Main Menu");

        int choice = input.readChoice("\n--- Order History ---", options);
        if (choice == all.size()) {
            return;
        }
        manageOrder(all.get(choice));
    }

    // Customization

    private void handleRemoveOptional(CartItem item) {
        ReadyMadeCrepe rmp = (ReadyMadeCrepe) item.getComponent().getBaseCrepe();
        List<Ingredient> removable = new ArrayList<>();
        for (IngredientPortion opt : rmp.getRecipe().getOptionalIngredients()) {
            if (rmp.canRemoveOptional(opt.getIngredient())) {
                removable.add(opt.getIngredient());
            }
        }
        if (removable.isEmpty()) {
            System.out.println("No optional ingredients remaining to remove.");
            return;
        }
        List<String> labels = new ArrayList<>();
        for (Ingredient ing : removable) {
            labels.add(ing.getName());
        }
        labels.add("Cancel");
        int idx = input.readChoice("Select optional ingredient to remove (free):", labels);
        if (idx == removable.size()) {
            return;
        }
        executeCommand(item, new RemoveOptionalIngredientCommand(item, removable.get(idx)));
    }

    private void handleAddExtra(CartItem item) {
        CrepeComponent comp = item.getComponent();
        List<Ingredient> available = new ArrayList<>();
        for (Ingredient extra : catalog.getExtraOptions(comp.getCategory())) {
            if (!comp.hasExtra(extra)) {
                available.add(extra);
            }
        }
        if (available.isEmpty()) {
            System.out.println("All available extras for this category are already added.");
            return;
        }
        List<String> labels = new ArrayList<>();
        for (Ingredient extra : available) {
            labels.add(extra.getName() + " (" + extra.getExtraQuantity() + " " + extra.getUnit()
                    + ", +" + extra.getExtraPrice() + " UZS)");
        }
        labels.add("Cancel");
        int idx = input.readChoice("Select extra ingredient to add:", labels);
        if (idx == available.size()) {
            return;
        }
        executeCommand(item, new AddExtraCommand(item, available.get(idx)));
    }

    private void handleRemoveExtra(CartItem item) {
        List<Ingredient> extras = item.getComponent().getExtras();
        if (extras.isEmpty()) {
            System.out.println("This crepe has no extra ingredients to remove.");
            return;
        }
        List<String> labels = new ArrayList<>();
        for (Ingredient extra : extras) {
            labels.add(extra.getName() + " (-" + extra.getExtraPrice() + " UZS)");
        }
        labels.add("Cancel");
        int idx = input.readChoice("Select extra ingredient to remove:", labels);
        if (idx == extras.size()) {
            return;
        }
        executeCommand(item, new RemoveExtraCommand(item, extras.get(idx)));
    }

    private void handleAddAddOn(CartItem item) {
        CustomCrepe cp = (CustomCrepe) item.getComponent().getBaseCrepe();
        List<IngredientPortion> allOptions = catalog.getByoOptions(IngredientRole.ADD_ON, cp.getCategory());
        List<IngredientPortion> available = new ArrayList<>();
        for (IngredientPortion opt : allOptions) {
            if (!cp.getAddOns().contains(opt)) {
                available.add(opt);
            }
        }
        if (available.isEmpty()) {
            System.out.println("No remaining add-ons available.");
            return;
        }
        List<String> labels = formatPortions(available);
        labels.add("Cancel");
        int idx = input.readChoice("Select add-on to add:", labels);
        if (idx == available.size()) {
            return;
        }
        executeCommand(item, new AddAddOnCommand(item, available.get(idx)));
    }

    private void handleRemoveAddOn(CartItem item) {
        CustomCrepe cp = (CustomCrepe) item.getComponent().getBaseCrepe();
        List<IngredientPortion> current = cp.getAddOns();
        if (current.isEmpty()) {
            System.out.println("No add-ons to remove.");
            return;
        }
        List<String> labels = formatPortions(current);
        labels.add("Cancel");
        int idx = input.readChoice("Select add-on to remove:", labels);
        if (idx == current.size()) {
            return;
        }
        executeCommand(item, new RemoveAddOnCommand(item, current.get(idx)));
    }

    private void handleAddSauce(CartItem item) {
        CustomCrepe cp = (CustomCrepe) item.getComponent().getBaseCrepe();
        List<IngredientPortion> allOptions = catalog.getByoOptions(IngredientRole.SAUCE, cp.getCategory());
        List<IngredientPortion> available = new ArrayList<>();
        for (IngredientPortion opt : allOptions) {
            if (!cp.getSauces().contains(opt)) {
                available.add(opt);
            }
        }
        if (available.isEmpty()) {
            System.out.println("No remaining sauces available.");
            return;
        }
        List<String> labels = formatPortions(available);
        labels.add("Cancel");
        int idx = input.readChoice("Select sauce to add:", labels);
        if (idx == available.size()) {
            return;
        }
        executeCommand(item, new AddSauceCommand(item, available.get(idx)));
    }

    private void handleRemoveSauce(CartItem item) {
        CustomCrepe cp = (CustomCrepe) item.getComponent().getBaseCrepe();
        List<IngredientPortion> current = cp.getSauces();
        if (current.isEmpty()) {
            System.out.println("No sauces to remove.");
            return;
        }
        List<String> labels = formatPortions(current);
        labels.add("Cancel");
        int idx = input.readChoice("Select sauce to remove:", labels);
        if (idx == current.size()) {
            return;
        }
        executeCommand(item, new RemoveSauceCommand(item, current.get(idx)));
    }

    private void executeCommand(CartItem item, CustomizationCommand cmd) {
        item.getHistory().execute(cmd);
        notification.send("Applied [" + cmd.getDescription() + "] to " + item.getId()
                + ". Updated item price: " + item.getPrice() + " UZS | Cart total: " + cart.getTotal() + " UZS.");
    }

    // Formatting and input

    private CartItem pickCartItem(String prompt) {
        List<CartItem> items = cart.getItems();
        List<String> labels = new ArrayList<>();
        for (CartItem item : items) {
            labels.add(item.getId() + ": " + item.getComponent().getName() + " (" + item.getPrice() + " UZS)");
        }
        labels.add("Cancel");
        int idx = input.readChoice(prompt, labels);
        return idx == items.size() ? null : items.get(idx);
    }

    /** Returns null if cancelled. */
    private IngredientPortion selectOnePortion(String prompt, List<IngredientPortion> options) {
        List<String> labels = formatPortions(options);
        labels.add(CANCEL_BUILD);
        int idx = input.readChoice(prompt, labels);
        return idx == options.size() ? null : options.get(idx);
    }

    /** Returns false if cancelled. */
    private boolean selectMultiplePortions(String prompt, List<IngredientPortion> options, int maxCount,
                                           CrepeBuilder builder, Consumer<IngredientPortion> addToBuilder) {
        List<IngredientPortion> remaining = new ArrayList<>(options);
        int count = 0;
        while (count < maxCount && !remaining.isEmpty()) {
            List<String> labels = formatPortions(remaining);
            labels.add("Done (" + count + "/" + maxCount + " selected)");
            labels.add(CANCEL_BUILD);
            int idx = input.readChoice(prompt + " [" + count + "/" + maxCount + "]", labels);
            if (idx == remaining.size()) {
                break;
            }
            if (idx == remaining.size() + 1) {
                return false;
            }
            IngredientPortion picked = remaining.remove(idx);
            addToBuilder.accept(picked);
            count++;
            notifySelection(picked.getIngredient().getName(), builder);
        }
        return true;
    }

    /** Returns false if cancelled. */
    private boolean selectExtrasForBuilder(CrepeBuilder builder, List<Ingredient> extraOptions) {
        List<Ingredient> remaining = new ArrayList<>(extraOptions);
        while (!remaining.isEmpty()) {
            List<String> labels = new ArrayList<>();
            for (Ingredient extra : remaining) {
                labels.add(extra.getName() + " (" + extra.getExtraQuantity() + " " + extra.getUnit()
                        + ", +" + extra.getExtraPrice() + " UZS)");
            }
            labels.add("Done selecting extras");
            labels.add(CANCEL_BUILD);
            int idx = input.readChoice("Select an extra ingredient:", labels);
            if (idx == remaining.size()) {
                break;
            }
            if (idx == remaining.size() + 1) {
                return false;
            }
            Ingredient picked = remaining.remove(idx);
            builder.addExtra(picked);
            notifySelection("extra " + picked.getName(), builder);
        }
        return true;
    }

    private void notifySelection(String selection, CrepeBuilder builder) {
        notification.send("Selected " + selection + ". Current crepe price: "
                + builder.getCurrentPrice() + " UZS.");
    }

    private void notifyBuildCancelled() {
        notification.send("Your crepe has been cancelled. Nothing was added to your cart.");
    }

    private List<String> formatPortions(List<IngredientPortion> portions) {
        List<String> labels = new ArrayList<>();
        for (IngredientPortion p : portions) {
            labels.add(p.getIngredient().getName() + " (" + p.getQuantityLabel() + ", " + p.getPrice() + " UZS)");
        }
        return labels;
    }

    private void printCartItemSummary(int number, CartItem item) {
        CrepeComponent comp = item.getComponent();
        String prefix = number > 0 ? number + ". " : "";
        System.out.println(prefix + "[" + item.getId() + "] " + comp.getName()
                + " (" + comp.getCategory().getLabel() + ", " + comp.getType().getLabel() + ") - "
                + item.getPrice() + " UZS");
        printPortions(comp);
    }

    private void printPortions(CrepeComponent comp) {
        for (IngredientPortion p : comp.getPortions()) {
            System.out.println("     - " + p.getRole().getLabel() + ": " + p.getIngredient().getName()
                    + " (" + p.getQuantityLabel() + ")"
                    + (p.getPrice() > 0 ? " [" + p.getPrice() + " UZS]" : ""));
        }
    }

    private String formatOrderSummary(Order o) {
        return o.getOrderId()
                + " | " + o.getStatus().getLabel()
                + " | Payment: " + o.getPaymentStatus().getLabel() + " (" + o.getPaymentMethod().getLabel() + ")"
                + " | Items: " + o.getItems().size()
                + " | Total: " + o.getTotal() + " UZS";
    }
}
