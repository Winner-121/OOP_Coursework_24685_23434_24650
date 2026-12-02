package crepe.product;

import crepe.exception.BusinessRuleException;

import java.util.List;

/** Recipe of a menu crepe. */
public class Recipe {
    private final String id;
    private final String name;
    private final CrepeCategory category;
    private final int basePrice;
    private final List<IngredientPortion> coreIngredients;
    private final List<IngredientPortion> optionalIngredients;
    private final IngredientPortion fixedSauce;

    public Recipe(String id, String name, CrepeCategory category, int basePrice,
                  List<IngredientPortion> coreIngredients,
                  List<IngredientPortion> optionalIngredients,
                  IngredientPortion fixedSauce) {
        if (id == null || id.isBlank()) {
            throw new BusinessRuleException("Recipe ID cannot be blank.");
        }
        if (name == null || name.isBlank()) {
            throw new BusinessRuleException("Recipe name cannot be blank.");
        }
        if (category == null) {
            throw new BusinessRuleException("Recipe category cannot be null.");
        }
        if (basePrice <= 0) {
            throw new BusinessRuleException("Recipe base price must be positive.");
        }
        if (coreIngredients == null || coreIngredients.isEmpty()) {
            throw new BusinessRuleException("Recipe must contain at least one core ingredient.");
        }
        this.id = id;
        this.name = name;
        this.category = category;
        this.basePrice = basePrice;
        this.coreIngredients = List.copyOf(coreIngredients);
        this.optionalIngredients = optionalIngredients == null ? List.of() : List.copyOf(optionalIngredients);
        this.fixedSauce = fixedSauce;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public CrepeCategory getCategory() {
        return category;
    }

    public int getBasePrice() {
        return basePrice;
    }

    public List<IngredientPortion> getCoreIngredients() {
        return coreIngredients;
    }

    public List<IngredientPortion> getOptionalIngredients() {
        return optionalIngredients;
    }

    public IngredientPortion getFixedSauce() {
        return fixedSauce;
    }

    public boolean isOptional(Ingredient i) {
        if (i == null) {
            return false;
        }
        for (IngredientPortion portion : optionalIngredients) {
            if (portion.getIngredient().equals(i)) {
                return true;
            }
        }
        return false;
    }
}
