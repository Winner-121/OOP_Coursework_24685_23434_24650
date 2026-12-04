package crepe.cart;

import crepe.exception.BusinessRuleException;
import crepe.product.CustomCrepe;
import crepe.product.IngredientPortion;
import crepe.product.Crepe;

/** Removes a sauce from a custom crepe. */
public class RemoveSauceCommand implements CustomizationCommand {
    private final CartItem item;
    private final IngredientPortion sauce;
    private int index = -1;

    public RemoveSauceCommand(CartItem item, IngredientPortion sauce) {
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
        int idx = cp.getSauces().indexOf(sauce);
        if (idx < 0) {
            throw new BusinessRuleException("Sauce is not present on this crepe.");
        }
        this.index = idx;
        cp.removeSauce(sauce);
    }

    @Override
    public void undo() {
        ensureUnlocked();
        CustomCrepe cp = requireCustom();
        if (index < 0) {
            throw new BusinessRuleException("Command has not been executed yet.");
        }
        cp.insertSauce(index, sauce);
    }

    @Override
    public String getDescription() {
        return "Remove sauce: " + sauce.getIngredient().getName();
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
