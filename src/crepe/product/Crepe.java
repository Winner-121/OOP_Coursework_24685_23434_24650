package crepe.product;

import crepe.exception.BusinessRuleException;

import java.util.List;

/** Base class for all crepes. */
public abstract class Crepe implements CrepeComponent {
    private final String name;
    private final CrepeCategory category;

    protected Crepe(String name, CrepeCategory category) {
        if (name == null || name.isBlank()) {
            throw new BusinessRuleException("Crepe name cannot be blank.");
        }
        if (category == null) {
            throw new BusinessRuleException("Crepe category cannot be null.");
        }
        this.name = name;
        this.category = category;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public CrepeCategory getCategory() {
        return category;
    }

    @Override
    public int getPrice() {
        return getBasePrice();
    }

    @Override
    public List<Ingredient> getExtras() {
        return List.of();
    }

    @Override
    public boolean hasExtra(Ingredient i) {
        return false;
    }

    @Override
    public CrepeComponent withoutExtra(Ingredient i) {
        return this;
    }

    @Override
    public Crepe getBaseCrepe() {
        return this;
    }

    public abstract int getBasePrice();

    @Override
    public abstract CrepeType getType();

    @Override
    public abstract List<IngredientPortion> getPortions();
}
