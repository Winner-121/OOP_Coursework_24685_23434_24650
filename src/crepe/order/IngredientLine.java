package crepe.order;

import crepe.exception.BusinessRuleException;
import crepe.product.IngredientPortion;
import crepe.product.IngredientRole;

/** Saved copy of one ingredient. */
public class IngredientLine {
    private final String ingredientId;
    private final String ingredientName;
    private final IngredientRole role;
    private final int quantity;
    private final String unit;
    private final int price;

    public IngredientLine(String ingredientId, String ingredientName, IngredientRole role,
                          int quantity, String unit, int price) {
        if (ingredientId == null || ingredientId.isBlank()) {
            throw new BusinessRuleException("Ingredient ID cannot be blank.");
        }
        if (ingredientName == null || ingredientName.isBlank()) {
            throw new BusinessRuleException("Ingredient name cannot be blank.");
        }
        if (role == null) {
            throw new BusinessRuleException("Ingredient role cannot be null.");
        }
        if (quantity <= 0) {
            throw new BusinessRuleException("Ingredient quantity must be positive.");
        }
        if (unit == null || unit.isBlank()) {
            throw new BusinessRuleException("Ingredient unit cannot be blank.");
        }
        if (price < 0) {
            throw new BusinessRuleException("Ingredient price cannot be negative.");
        }
        this.ingredientId = ingredientId;
        this.ingredientName = ingredientName;
        this.role = role;
        this.quantity = quantity;
        this.unit = unit;
        this.price = price;
    }

    public static IngredientLine from(IngredientPortion p) {
        if (p == null) {
            throw new BusinessRuleException("Ingredient portion cannot be null.");
        }
        return new IngredientLine(
                p.getIngredient().getId(),
                p.getIngredient().getName(),
                p.getRole(),
                p.getQuantity(),
                p.getIngredient().getUnit(),
                p.getPrice()
        );
    }

    public String getIngredientId() {
        return ingredientId;
    }

    public String getIngredientName() {
        return ingredientName;
    }

    public IngredientRole getRole() {
        return role;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getUnit() {
        return unit;
    }

    public int getPrice() {
        return price;
    }
}
