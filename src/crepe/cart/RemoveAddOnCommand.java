package crepe.cart;

import crepe.exception.BusinessRuleException;
import crepe.product.CustomCrepe;
import crepe.product.IngredientPortion;
import crepe.product.Crepe;

/** Removes an add-on from a custom crepe. */
public class RemoveAddOnCommand implements CustomizationCommand {
    private final CartItem item;
    private final IngredientPortion addOn;
    private int index = -1;

    public RemoveAddOnCommand(CartItem item, IngredientPortion addOn) {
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
        int idx = cp.getAddOns().indexOf(addOn);
        if (idx < 0) {
            throw new BusinessRuleException("Add-on is not present on this crepe.");
        }
        this.index = idx;
        cp.removeAddOn(addOn);
    }

    @Override
    public void undo() {
        ensureUnlocked();
        CustomCrepe cp = requireCustom();
        if (index < 0) {
            throw new BusinessRuleException("Command has not been executed yet.");
        }
        cp.insertAddOn(index, addOn);
    }

    @Override
    public String getDescription() {
        return "Remove add-on: " + addOn.getIngredient().getName();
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
