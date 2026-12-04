package crepe.cart;

import crepe.exception.BusinessRuleException;
import crepe.product.CustomCrepe;
import crepe.product.IngredientPortion;
import crepe.product.Crepe;

/** Adds a sauce to a custom crepe. */
public class AddSauceCommand implements CustomizationCommand {
    private final CartItem item;
    private final IngredientPortion sauce;

    public AddSauceCommand(CartItem item, IngredientPortion sauce) {
        if (item == null) {
            throw new BusinessRuleException("Cart item cannot be null.");
        }
        if (sauce == null) {
            throw new BusinessRuleException("Sauce cannot be null.");
        }
        this.item = item;
        this.sauce = sauce;
    }

    @Override
    public void execute() {
        ensureUnlocked();
        CustomCrepe cp = requireCustom();
        cp.addSauce(sauce);
    }

    @Override
    public void undo() {
        ensureUnlocked();
        CustomCrepe cp = requireCustom();
        cp.removeSauce(sauce);
    }

    @Override
    public String getDescription() {
        return "Add sauce: " + sauce.getIngredient().getName() + " (+" + sauce.getPrice() + " UZS)";
    }

    private void ensureUnlocked() {
        if (item.isLocked()) {
            throw new BusinessRuleException("Cannot modify locked cart item " + item.getId() + ".");
        }
    }

    private CustomCrepe requireCustom() {
        Crepe base = item.getComponent().getBaseCrepe();
        if (!(base instanceof CustomCrepe cp)) {
            throw new BusinessRuleException("Sauces can only be customized on custom crepes.");
        }
        return cp;
    }
}
