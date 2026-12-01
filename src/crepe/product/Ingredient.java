package crepe.product;

import crepe.exception.BusinessRuleException;

import java.util.Objects;

/** An ingredient from the catalog. */
public class Ingredient {
    private final String id;
    private final String name;
    private final CrepeCategory category;
    private final String unit;
    private final int extraQuantity;
    private final int extraPrice;

    public Ingredient(String id, String name, CrepeCategory category,
                      String unit, int extraQuantity, int extraPrice) {
        if (id == null || id.isBlank()) {
            throw new BusinessRuleException("Ingredient ID cannot be blank.");
        }
        if (name == null || name.isBlank()) {
            throw new BusinessRuleException("Ingredient name cannot be blank.");
        }
        if (category == null) {
            throw new BusinessRuleException("Ingredient category cannot be null.");
        }
        if (unit == null || unit.isBlank()) {
            throw new BusinessRuleException("Ingredient unit cannot be blank.");
        }
        if (extraQuantity < 0 || extraPrice < 0) {
            throw new BusinessRuleException("Extra quantity and price cannot be negative.");
        }
        this.id = id;
        this.name = name;
        this.category = category;
        this.unit = unit;
        this.extraQuantity = extraQuantity;
        this.extraPrice = extraPrice;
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

    public String getUnit() {
        return unit;
    }

    public int getExtraQuantity() {
        return extraQuantity;
    }

    public int getExtraPrice() {
        return extraPrice;
    }

    public boolean isExtraAllowed() {
        return extraQuantity > 0 && extraPrice > 0;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Ingredient that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return name;
    }
}
