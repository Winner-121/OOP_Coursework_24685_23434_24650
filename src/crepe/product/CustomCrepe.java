package crepe.product;

import crepe.exception.BusinessRuleException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A build-your-own crepe. */
public class CustomCrepe extends Crepe {
    private final IngredientPortion base;
    private final IngredientPortion mainFilling;
    private final List<IngredientPortion> addOns;
    private final List<IngredientPortion> sauces;

    CustomCrepe(String name, CrepeCategory category,
                  IngredientPortion base, IngredientPortion mainFilling,
                  List<IngredientPortion> addOns, List<IngredientPortion> sauces) {
        super(name, category);
        this.base = base;
        this.mainFilling = mainFilling;
        this.addOns = new ArrayList<>(addOns);
        this.sauces = new ArrayList<>(sauces);
    }

    @Override
    public int getBasePrice() {
        int sum = base.getPrice() + mainFilling.getPrice();
        for (IngredientPortion p : addOns) {
            sum += p.getPrice();
        }
        for (IngredientPortion p : sauces) {
            sum += p.getPrice();
        }
        return sum;
    }

    @Override
    public CrepeType getType() {
        return CrepeType.CUSTOM;
    }

    @Override
    public List<IngredientPortion> getPortions() {
        List<IngredientPortion> portions = new ArrayList<>();
        portions.add(base);
        portions.add(mainFilling);
        portions.addAll(addOns);
        portions.addAll(sauces);
        return Collections.unmodifiableList(portions);
    }

    public IngredientPortion getBase() {
        return base;
    }

    public IngredientPortion getMainFilling() {
        return mainFilling;
    }

    public List<IngredientPortion> getAddOns() {
        return Collections.unmodifiableList(addOns);
    }

    public List<IngredientPortion> getSauces() {
        return Collections.unmodifiableList(sauces);
    }

    public void addAddOn(IngredientPortion p) {
        validatePortionForList(p, IngredientRole.ADD_ON, addOns, CrepeBuilder.MAX_ADD_ONS, "add-ons");
        addOns.add(p);
    }

    public void insertAddOn(int index, IngredientPortion p) {
        validatePortionForList(p, IngredientRole.ADD_ON, addOns, CrepeBuilder.MAX_ADD_ONS, "add-ons");
        int safeIndex = Math.max(0, Math.min(index, addOns.size()));
        addOns.add(safeIndex, p);
    }

    public void removeAddOn(IngredientPortion p) {
        if (p == null || !addOns.contains(p)) {
            throw new BusinessRuleException("Add-on is not present on this crepe.");
        }
        if (addOns.size() + sauces.size() <= 1) {
            throw new BusinessRuleException("Custom crepe must keep at least one add-on or sauce.");
        }
        addOns.remove(p);
    }

    public void addSauce(IngredientPortion p) {
        validatePortionForList(p, IngredientRole.SAUCE, sauces, CrepeBuilder.MAX_SAUCES, "sauces");
        sauces.add(p);
    }

    public void insertSauce(int index, IngredientPortion p) {
        validatePortionForList(p, IngredientRole.SAUCE, sauces, CrepeBuilder.MAX_SAUCES, "sauces");
        int safeIndex = Math.max(0, Math.min(index, sauces.size()));
        sauces.add(safeIndex, p);
    }

    public void removeSauce(IngredientPortion p) {
        if (p == null || !sauces.contains(p)) {
            throw new BusinessRuleException("Sauce is not present on this crepe.");
        }
        if (addOns.size() + sauces.size() <= 1) {
            throw new BusinessRuleException("Custom crepe must keep at least one add-on or sauce.");
        }
        sauces.remove(p);
    }

    private void validatePortionForList(IngredientPortion p, IngredientRole expectedRole,
                                        List<IngredientPortion> target, int maxAllowed, String label) {
        if (p == null || p.getRole() != expectedRole) {
            throw new BusinessRuleException("Invalid ingredient role for " + label + ".");
        }
        if (p.getIngredient().getCategory() != getCategory()) {
            throw new BusinessRuleException("Ingredient category must match " + getCategory().getLabel() + ".");
        }
        if (target.size() >= maxAllowed) {
            throw new BusinessRuleException("Maximum number of " + label + " (" + maxAllowed + ") reached.");
        }
        for (IngredientPortion existing : target) {
            if (existing.getIngredient().equals(p.getIngredient())) {
                throw new BusinessRuleException(p.getIngredient().getName() + " is already selected.");
            }
        }
    }
}
