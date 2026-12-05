package crepe.order;

import crepe.exception.BusinessRuleException;
import crepe.product.ExtraIngredientDecorator;
import crepe.product.Ingredient;
import crepe.product.IngredientPortion;
import crepe.product.IngredientRole;
import crepe.product.MenuCatalog;
import crepe.product.Crepe;
import crepe.product.CrepeBuilder;
import crepe.product.CrepeCategory;
import crepe.product.CrepeComponent;
import crepe.product.CrepeType;
import crepe.product.ReadyMadeCrepe;

import java.util.ArrayList;
import java.util.List;

/** Saved copy of an ordered crepe; can be reordered. */
public class OrderItem {
    private final String crepeName;
    private final CrepeCategory category;
    private final CrepeType type;
    private final String recipeId;
    private final int basePrice;
    private final List<String> removedOptionalIds;
    private final List<IngredientLine> lines;

    public OrderItem(String crepeName, CrepeCategory category, CrepeType type,
                     String recipeId, int basePrice,
                     List<String> removedOptionalIds, List<IngredientLine> lines) {
        if (crepeName == null || crepeName.isBlank()) {
            throw new BusinessRuleException("Crepe name cannot be blank.");
        }
        if (category == null || type == null) {
            throw new BusinessRuleException("Crepe category and type cannot be null.");
        }
        if (basePrice < 0) {
            throw new BusinessRuleException("Base price cannot be negative.");
        }
        if (lines == null || lines.isEmpty()) {
            throw new BusinessRuleException("Order item must contain at least one ingredient line.");
        }
        this.crepeName = crepeName;
        this.category = category;
        this.type = type;
        this.recipeId = recipeId;
        this.basePrice = basePrice;
        this.removedOptionalIds = removedOptionalIds == null ? List.of() : List.copyOf(removedOptionalIds);
        this.lines = List.copyOf(lines);
    }

    public static OrderItem snapshotOf(CrepeComponent p) {
        if (p == null) {
            throw new BusinessRuleException("Crepe component cannot be null.");
        }
        Crepe base = p.getBaseCrepe();
        String recipeId = null;
        List<String> removedIds = new ArrayList<>();
        if (base instanceof ReadyMadeCrepe rmp) {
            recipeId = rmp.getRecipeId().orElse(null);
            for (Ingredient removed : rmp.getRemovedOptionals()) {
                removedIds.add(removed.getId());
            }
        }
        List<IngredientLine> lines = new ArrayList<>();
        for (IngredientPortion portion : p.getPortions()) {
            lines.add(IngredientLine.from(portion));
        }
        return new OrderItem(
                p.getName(),
                p.getCategory(),
                p.getType(),
                recipeId,
                base.getBasePrice(),
                removedIds,
                lines
        );
    }

    public CrepeComponent rebuild(MenuCatalog catalog) {
        if (catalog == null) {
            throw new BusinessRuleException("Menu catalog cannot be null.");
        }
        if (type == CrepeType.READY_MADE) {
            ReadyMadeCrepe rmp = new ReadyMadeCrepe(catalog.getRecipe(recipeId));
            for (String optId : removedOptionalIds) {
                rmp.removeOptional(catalog.getIngredient(optId));
            }
            CrepeComponent rebuilt = rmp;
            for (IngredientLine line : lines) {
                if (line.getRole() == IngredientRole.EXTRA) {
                    rebuilt = new ExtraIngredientDecorator(rebuilt, catalog.getIngredient(line.getIngredientId()));
                }
            }
            return rebuilt;
        }

        CrepeBuilder builder = new CrepeBuilder().selectCategory(category);
        for (IngredientLine line : lines) {
            switch (line.getRole()) {
                case BASE -> builder.selectBase(catalog.getByoOption(IngredientRole.BASE, line.getIngredientId()));
                case MAIN_FILLING -> builder.selectMainFilling(catalog.getByoOption(IngredientRole.MAIN_FILLING, line.getIngredientId()));
                case ADD_ON -> builder.addAddOn(catalog.getByoOption(IngredientRole.ADD_ON, line.getIngredientId()));
                case SAUCE -> builder.addSauce(catalog.getByoOption(IngredientRole.SAUCE, line.getIngredientId()));
                case EXTRA -> builder.addExtra(catalog.getIngredient(line.getIngredientId()));
                default -> { }
            }
        }
        return builder.build();
    }

    public int getPrice() {
        int extrasTotal = 0;
        for (IngredientLine line : lines) {
            if (line.getRole() == IngredientRole.EXTRA) {
                extrasTotal += line.getPrice();
            }
        }
        return basePrice + extrasTotal;
    }

    public String getCrepeName() {
        return crepeName;
    }

    public CrepeCategory getCategory() {
        return category;
    }

    public CrepeType getType() {
        return type;
    }

    public String getRecipeId() {
        return recipeId;
    }

    public int getBasePrice() {
        return basePrice;
    }

    public List<IngredientLine> getLines() {
        return lines;
    }

    public List<String> getRemovedOptionalIds() {
        return removedOptionalIds;
    }
}
