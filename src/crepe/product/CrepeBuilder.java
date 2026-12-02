package crepe.product;

import crepe.exception.BusinessRuleException;

import java.util.ArrayList;
import java.util.List;

/** Builder pattern: creates a valid custom crepe step by step. */
public class CrepeBuilder {
    public static final int MAX_ADD_ONS = 3;
    public static final int MAX_SAUCES = 2;

    private CrepeCategory category;
    private IngredientPortion base;
    private IngredientPortion mainFilling;
    private final List<IngredientPortion> addOns = new ArrayList<>();
    private final List<IngredientPortion> sauces = new ArrayList<>();
    private final List<Ingredient> extras = new ArrayList<>();

    public CrepeBuilder selectCategory(CrepeCategory c) {
        if (c == null) {
            throw new BusinessRuleException("Category cannot be null.");
        }
        if (this.category != null && this.category != c) {
            this.base = null;
            this.mainFilling = null;
            this.addOns.clear();
            this.sauces.clear();
            this.extras.clear();
        }
        this.category = c;
        return this;
    }

    public CrepeBuilder selectBase(IngredientPortion p) {
        if (p == null || p.getRole() != IngredientRole.BASE) {
            throw new BusinessRuleException("Please choose a valid crepe base.");
        }
        ensureCategoryMatches(p.getIngredient());
        this.base = p;
        return this;
    }

    public CrepeBuilder selectMainFilling(IngredientPortion p) {
        if (p == null || p.getRole() != IngredientRole.MAIN_FILLING) {
            throw new BusinessRuleException("Please choose a valid main filling.");
        }
        ensureCategoryMatches(p.getIngredient());
        this.mainFilling = p;
        return this;
    }

    public CrepeBuilder addAddOn(IngredientPortion p) {
        if (p == null || p.getRole() != IngredientRole.ADD_ON) {
            throw new BusinessRuleException("Please choose a valid add-on.");
        }
        ensureCategoryMatches(p.getIngredient());
        if (addOns.size() >= MAX_ADD_ONS) {
            throw new BusinessRuleException("You can select at most " + MAX_ADD_ONS + " add-ons.");
        }
        for (IngredientPortion existing : addOns) {
            if (existing.getIngredient().equals(p.getIngredient())) {
                throw new BusinessRuleException(p.getIngredient().getName() + " is already added as an add-on.");
            }
        }
        addOns.add(p);
        return this;
    }

    public CrepeBuilder removeAddOn(IngredientPortion p) {
        addOns.remove(p);
        return this;
    }

    public CrepeBuilder addSauce(IngredientPortion p) {
        if (p == null || p.getRole() != IngredientRole.SAUCE) {
            throw new BusinessRuleException("Please choose a valid sauce.");
        }
        ensureCategoryMatches(p.getIngredient());
        if (sauces.size() >= MAX_SAUCES) {
            throw new BusinessRuleException("You can select at most " + MAX_SAUCES + " sauces.");
        }
        for (IngredientPortion existing : sauces) {
            if (existing.getIngredient().equals(p.getIngredient())) {
                throw new BusinessRuleException(p.getIngredient().getName() + " is already added as a sauce.");
            }
        }
        sauces.add(p);
        return this;
    }

    public CrepeBuilder removeSauce(IngredientPortion p) {
        sauces.remove(p);
        return this;
    }

    public CrepeBuilder addExtra(Ingredient i) {
        if (i == null || !i.isExtraAllowed()) {
            throw new BusinessRuleException("This ingredient cannot be added as an extra.");
        }
        ensureCategoryMatches(i);
        if (extras.contains(i)) {
            throw new BusinessRuleException("Extra " + i.getName() + " can only be added once.");
        }
        extras.add(i);
        return this;
    }

    public CrepeBuilder removeExtra(Ingredient i) {
        extras.remove(i);
        return this;
    }

    /** Price of the current selection. */
    public int getCurrentPrice() {
        int sum = 0;
        if (base != null) {
            sum += base.getPrice();
        }
        if (mainFilling != null) {
            sum += mainFilling.getPrice();
        }
        for (IngredientPortion p : addOns) {
            sum += p.getPrice();
        }
        for (IngredientPortion p : sauces) {
            sum += p.getPrice();
        }
        for (Ingredient i : extras) {
            sum += i.getExtraPrice();
        }
        return sum;
    }

    public boolean isReady() {
        return category != null
                && base != null
                && mainFilling != null
                && addOns.size() <= MAX_ADD_ONS
                && sauces.size() <= MAX_SAUCES
                && (addOns.size() + sauces.size()) >= 1;
    }

    public void validate() {
        if (category == null) {
            throw new BusinessRuleException("Crepe category must be selected.");
        }
        if (base == null || base.getRole() != IngredientRole.BASE) {
            throw new BusinessRuleException("Custom crepe requires exactly one base.");
        }
        if (mainFilling == null || mainFilling.getRole() != IngredientRole.MAIN_FILLING) {
            throw new BusinessRuleException("Custom crepe requires exactly one main filling.");
        }
        if (addOns.size() > MAX_ADD_ONS) {
            throw new BusinessRuleException("Custom crepe allows at most " + MAX_ADD_ONS + " add-ons.");
        }
        if (sauces.size() > MAX_SAUCES) {
            throw new BusinessRuleException("Custom crepe allows at most " + MAX_SAUCES + " sauces.");
        }
        if (addOns.isEmpty() && sauces.isEmpty()) {
            throw new BusinessRuleException("Custom crepe must include at least one add-on or sauce.");
        }
        ensureCategoryMatches(base.getIngredient());
        ensureCategoryMatches(mainFilling.getIngredient());
        for (IngredientPortion p : addOns) {
            ensureCategoryMatches(p.getIngredient());
        }
        for (IngredientPortion p : sauces) {
            ensureCategoryMatches(p.getIngredient());
        }
        for (Ingredient i : extras) {
            if (!i.isExtraAllowed()) {
                throw new BusinessRuleException(i.getName() + " is not allowed as an extra.");
            }
            ensureCategoryMatches(i);
        }
    }

    public CrepeComponent build() {
        validate();
        String name = "Custom " + category.getLabel() + " Crepe";
        CrepeComponent component = new CustomCrepe(name, category, base, mainFilling, addOns, sauces);
        for (Ingredient extra : extras) {
            component = new ExtraIngredientDecorator(component, extra);
        }
        return component;
    }

    public CrepeBuilder reset() {
        this.category = null;
        this.base = null;
        this.mainFilling = null;
        this.addOns.clear();
        this.sauces.clear();
        this.extras.clear();
        return this;
    }

    private void ensureCategoryMatches(Ingredient ingredient) {
        if (category == null) {
            throw new BusinessRuleException("Please select crepe category before choosing ingredients.");
        }
        if (ingredient.getCategory() != category) {
            throw new BusinessRuleException(
                    ingredient.getName() + " belongs to the " + ingredient.getCategory().getLabel()
                            + " category, not " + category.getLabel() + "."
            );
        }
    }
}
