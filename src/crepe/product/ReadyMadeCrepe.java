package crepe.product;

import crepe.exception.BusinessRuleException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** A menu crepe; optional ingredients can be removed. */
public class ReadyMadeCrepe extends Crepe {
    private final Recipe recipe;
    private final Set<Ingredient> removedOptionals;

    public ReadyMadeCrepe(Recipe recipe) {
        super(requireRecipe(recipe).getName(), recipe.getCategory());
        this.recipe = recipe;
        this.removedOptionals = new LinkedHashSet<>();
    }

    private static Recipe requireRecipe(Recipe recipe) {
        if (recipe == null) {
            throw new BusinessRuleException("Recipe cannot be null.");
        }
        return recipe;
    }

    public Recipe getRecipe() {
        return recipe;
    }

    @Override
    public int getBasePrice() {
        return recipe.getBasePrice();
    }

    @Override
    public CrepeType getType() {
        return CrepeType.READY_MADE;
    }

    @Override
    public List<IngredientPortion> getPortions() {
        List<IngredientPortion> portions = new ArrayList<>(recipe.getCoreIngredients());
        for (IngredientPortion optional : recipe.getOptionalIngredients()) {
            if (!removedOptionals.contains(optional.getIngredient())) {
                portions.add(optional);
            }
        }
        if (recipe.getFixedSauce() != null) {
            portions.add(recipe.getFixedSauce());
        }
        return Collections.unmodifiableList(portions);
    }

    public Optional<String> getRecipeId() {
        return Optional.of(recipe.getId());
    }

    public Set<Ingredient> getRemovedOptionals() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(removedOptionals));
    }

    public boolean canRemoveOptional(Ingredient i) {
        return i != null && recipe.isOptional(i) && !removedOptionals.contains(i);
    }

    public void removeOptional(Ingredient i) {
        if (i == null || !recipe.isOptional(i)) {
            throw new BusinessRuleException("Only optional ingredients can be removed from " + getName() + ".");
        }
        if (!removedOptionals.add(i)) {
            throw new BusinessRuleException(i.getName() + " has already been removed.");
        }
    }

    public void restoreOptional(Ingredient i) {
        if (i == null || !removedOptionals.remove(i)) {
            throw new BusinessRuleException("Cannot restore optional ingredient: " + (i == null ? "null" : i.getName()));
        }
    }
}
