package crepe.product;

import crepe.exception.BusinessRuleException;

import java.util.Objects;

/** An ingredient with role, quantity and price. */
public class IngredientPortion {
    private final Ingredient ingredient;
    private final IngredientRole role;
    private final int quantity;
    private final int price;

    public IngredientPortion(Ingredient ingredient, IngredientRole role, int quantity, int price) {
        if (ingredient == null) {
            throw new BusinessRuleException("Ingredient cannot be null.");
        }
        if (role == null) {
            throw new BusinessRuleException("Ingredient role cannot be null.");
        }
        if (quantity <= 0) {
            throw new BusinessRuleException("Ingredient quantity must be positive.");
        }
        if (price < 0) {
            throw new BusinessRuleException("Ingredient price cannot be negative.");
        }
        this.ingredient = ingredient;
        this.role = role;
        this.quantity = quantity;
        this.price = price;
    }

    public Ingredient getIngredient() {
        return ingredient;
    }

    public IngredientRole getRole() {
        return role;
    }

    public int getQuantity() {
        return quantity;
    }

    public int getPrice() {
        return price;
    }

    public String getQuantityLabel() {
        return quantity + " " + ingredient.getUnit();
    }

    public static IngredientPortion forExtra(Ingredient ingredient) {
        if (ingredient == null) {
            throw new BusinessRuleException("Extra ingredient cannot be null.");
        }
        if (!ingredient.isExtraAllowed()) {
            throw new BusinessRuleException(ingredient.getName() + " cannot be added as an extra.");
        }
        return new IngredientPortion(
                ingredient,
                IngredientRole.EXTRA,
                ingredient.getExtraQuantity(),
                ingredient.getExtraPrice()
        );
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof IngredientPortion that)) return false;
        return quantity == that.quantity
                && price == that.price
                && Objects.equals(ingredient, that.ingredient)
                && role == that.role;
    }

    @Override
    public int hashCode() {
        return Objects.hash(ingredient, role, quantity, price);
    }
}
