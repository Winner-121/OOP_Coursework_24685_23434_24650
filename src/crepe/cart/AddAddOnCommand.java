package crepe.cart;

import crepe.exception.BusinessRuleException;
import crepe.product.CustomCrepe;
import crepe.product.IngredientPortion;
import crepe.product.Crepe;

/** Adds an add-on to a custom crepe. */
public class AddAddOnCommand implements CustomizationCommand {
    private final CartItem item;
    private final IngredientPortion addOn;

    public AddAddOnCommand(CartItem item, IngredientPortion addOn) {
        if (item == null) {
            throw new BusinessRuleException("Cart item cannot be null.");
        }
        if (addOn == null) {
            throw new BusinessRuleException("Add-on cannot be null.");
        }
        this.item = item;
        this.addOn = addOn;
    }

    @Override
    public void execute() {
        ensureUnlocked();
        CustomCrepe cp = requireCustom();
        cp.addAddOn(addOn);
    }

    @Override
    public void undo() {
        ensureUnlocked();
        CustomCrepe cp = requireCustom();
        cp.removeAddOn(addOn);
    }

    @Override
    public String getDescription() {
        return "Add add-on: " + addOn.getIngredient().getName() + " (+" + addOn.getPrice() + " UZS)";
    }

    private void ensureUnlocked() {
        if (item.isLocked()) {
            throw new BusinessRuleException("Cannot modify locked cart item " + item.getId() + ".");
        }
    }

    private CustomCrepe requireCustom() {
        Crepe base = item.getComponent().getBaseCrepe();
        if (!(base instanceof CustomCrepe cp)) {
            throw new BusinessRuleException("Add-ons can only be customized on custom crepes.");
        }
        return cp;
    }
}
