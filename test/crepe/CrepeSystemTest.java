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

/** Tests for core product, pattern, cart and discount rules. */
public class CrepeSystemTest {
    private static int passed = 0;

    public static void main(String[] args) {
        MenuCatalog catalog = MenuCatalog.createDefault();

        testReadyMadeAndOptionalRemoval(catalog);
        testDecoratorRulesAndChainRemoval(catalog);
        testBuilderValidationAndSuccess(catalog);
        testCommandsAndUndoPerCartItem(catalog);
        testDiscountCalculatorFloorRounding();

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
