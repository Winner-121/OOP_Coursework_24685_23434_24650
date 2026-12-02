package crepe.product;

import java.util.List;

/** Decorator pattern: any crepe, with or without extras. */
public interface CrepeComponent {
    String getName();

    CrepeCategory getCategory();

    CrepeType getType();

    int getPrice();

    List<IngredientPortion> getPortions();

    List<Ingredient> getExtras();

    boolean hasExtra(Ingredient i);

    CrepeComponent withoutExtra(Ingredient i);

    Crepe getBaseCrepe();
}
