package crepe.cart;

import crepe.exception.BusinessRuleException;
import crepe.product.Ingredient;
import crepe.product.CrepeComponent;

/** Removes an extra. */
public class RemoveExtraCommand implements CustomizationCommand {
    private final CartItem item;
    private final Ingredient extra;
    private CrepeComponent previous;

    public RemoveExtraCommand(CartItem item, Ingredient extra) {
        if (item == null) {
            throw new BusinessRuleException("Cart item cannot be null.");
        }
        if (extra == null) {
            throw new BusinessRuleException("Extra ingredient cannot be null.");
        }
        this.item = item;
        this.extra = extra;
    }

    @Override
    public void execute() {
        if (item.isLocked()) {
            throw new BusinessRuleException("Cannot modify locked cart item " + item.getId() + ".");
        }
        CrepeComponent current = item.getComponent();
        if (!current.hasExtra(extra)) {
            throw new BusinessRuleException("Extra " + extra.getName() + " is not present on this crepe.");
        }
        this.previous = current;
        item.replaceComponent(current.withoutExtra(extra));
    }

    @Override
    public void undo() {
        if (item.isLocked()) {
            throw new BusinessRuleException("Cannot modify locked cart item " + item.getId() + ".");
        }
        if (previous == null) {
            throw new BusinessRuleException("Command has not been executed yet.");
        }
        item.replaceComponent(previous);
    }

    @Override
    public String getDescription() {
        return "Remove extra: " + extra.getName();
    }
}
