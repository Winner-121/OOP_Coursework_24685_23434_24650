package crepe.cart;

import crepe.exception.BusinessRuleException;
import crepe.product.Ingredient;
import crepe.product.Crepe;
import crepe.product.ReadyMadeCrepe;

/** Removes a free optional ingredient. */
public class RemoveOptionalIngredientCommand implements CustomizationCommand {
    private final CartItem item;
    private final Ingredient ingredient;

    public RemoveOptionalIngredientCommand(CartItem item, Ingredient ingredient) {
        if (item == null) {
            throw new BusinessRuleException("Cart item cannot be null.");
        }
        if (ingredient == null) {
            throw new BusinessRuleException("Ingredient cannot be null.");
        }
        this.item = item;
        this.ingredient = ingredient;
    }

    @Override
    public void execute() {
        ensureUnlocked();
        ReadyMadeCrepe rmp = requireReadyMade();
        rmp.removeOptional(ingredient);
    }

    @Override
    public void undo() {
        ensureUnlocked();
        ReadyMadeCrepe rmp = requireReadyMade();
        rmp.restoreOptional(ingredient);
    }

    @Override
    public String getDescription() {
        return "Remove optional ingredient: " + ingredient.getName();
    }

    private void ensureUnlocked() {
        if (item.isLocked()) {
            throw new BusinessRuleException("Cannot modify locked cart item " + item.getId() + ".");
        }
    }

    private ReadyMadeCrepe requireReadyMade() {
        Crepe base = item.getComponent().getBaseCrepe();
        if (!(base instanceof ReadyMadeCrepe rmp)) {
            throw new BusinessRuleException("Optional ingredients can only be removed from ready-made crepes.");
        }
        return rmp;
    }
}
