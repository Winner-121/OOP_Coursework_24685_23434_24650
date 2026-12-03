package crepe.product;

import crepe.exception.BusinessRuleException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Adds one extra to a crepe. */
public class ExtraIngredientDecorator extends CrepeDecorator {
    private final Ingredient extra;

    public ExtraIngredientDecorator(CrepeComponent wrapped, Ingredient extra) {
        super(wrapped);
        this.extra = extra;
        validate();
    }

    public Ingredient getExtra() {
        return extra;
    }

    @Override
    public int getPrice() {
        return wrapped.getPrice() + extra.getExtraPrice();
    }

    @Override
    public List<IngredientPortion> getPortions() {
        List<IngredientPortion> portions = new ArrayList<>(wrapped.getPortions());
        portions.add(IngredientPortion.forExtra(extra));
        return Collections.unmodifiableList(portions);
    }

    @Override
    public List<Ingredient> getExtras() {
        List<Ingredient> extras = new ArrayList<>(wrapped.getExtras());
        extras.add(extra);
        return Collections.unmodifiableList(extras);
    }

    @Override
    public boolean hasExtra(Ingredient i) {
        if (i == null) {
            return false;
        }
        return extra.equals(i) || wrapped.hasExtra(i);
    }

    @Override
    public CrepeComponent withoutExtra(Ingredient i) {
        if (i == null) {
            return this;
        }
        if (extra.equals(i)) {
            return wrapped;
        }
        CrepeComponent updatedWrapped = wrapped.withoutExtra(i);
        if (updatedWrapped == wrapped) {
            return this;
        }
        return new ExtraIngredientDecorator(updatedWrapped, extra);
    }

    private void validate() {
        if (extra == null) {
            throw new BusinessRuleException("Extra ingredient cannot be null.");
        }
        if (!extra.isExtraAllowed()) {
            throw new BusinessRuleException(extra.getName() + " cannot be added as an extra.");
        }
        if (extra.getCategory() != wrapped.getCategory()) {
            throw new BusinessRuleException(
                    "Extra ingredient " + extra.getName() + " (" + extra.getCategory().getLabel()
                            + ") does not match crepe category (" + wrapped.getCategory().getLabel() + ")."
            );
        }
        if (wrapped.hasExtra(extra)) {
            throw new BusinessRuleException("Extra " + extra.getName() + " can only be added once per crepe.");
        }
    }
}
