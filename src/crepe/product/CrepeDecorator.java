package crepe.product;

import crepe.exception.BusinessRuleException;

import java.util.List;

/** Base decorator wrapping a crepe. */
public abstract class CrepeDecorator implements CrepeComponent {
    protected final CrepeComponent wrapped;

    protected CrepeDecorator(CrepeComponent wrapped) {
        if (wrapped == null) {
            throw new BusinessRuleException("Wrapped crepe component cannot be null.");
        }
        this.wrapped = wrapped;
    }

    @Override
    public String getName() {
        return wrapped.getName();
    }

    @Override
    public CrepeCategory getCategory() {
        return wrapped.getCategory();
    }

    @Override
    public CrepeType getType() {
        return wrapped.getType();
    }

    @Override
    public Crepe getBaseCrepe() {
        return wrapped.getBaseCrepe();
    }

    @Override
    public abstract int getPrice();

    @Override
    public abstract List<IngredientPortion> getPortions();

    @Override
    public abstract List<Ingredient> getExtras();

    @Override
    public abstract boolean hasExtra(Ingredient i);

    @Override
    public abstract CrepeComponent withoutExtra(Ingredient i);
}
