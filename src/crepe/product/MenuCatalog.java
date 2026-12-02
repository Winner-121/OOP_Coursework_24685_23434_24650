package crepe.product;

import crepe.exception.BusinessRuleException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** All ingredients, recipes and build-your-own options. */
public class MenuCatalog {
    private final Map<String, Recipe> recipes;
    private final Map<String, Ingredient> ingredients;
    private final List<IngredientPortion> byoOptions;

    private MenuCatalog(Map<String, Recipe> recipes,
                        Map<String, Ingredient> ingredients,
                        List<IngredientPortion> byoOptions) {
        this.recipes = Collections.unmodifiableMap(new LinkedHashMap<>(recipes));
        this.ingredients = Collections.unmodifiableMap(new LinkedHashMap<>(ingredients));
        this.byoOptions = List.copyOf(byoOptions);
    }

    public static MenuCatalog createDefault() {
        Map<String, Ingredient> ing = new LinkedHashMap<>();
        List<IngredientPortion> byo = new ArrayList<>();
        Map<String, Recipe> rec = new LinkedHashMap<>();

        // Sweet bases (no extras)
        Ingredient buttermilkBase = addIng(ing, "sweet_base_buttermilk", "Classic Buttermilk Base", CrepeCategory.SWEET, "g", 0, 0);
        Ingredient cocoaBase = addIng(ing, "sweet_base_cocoa", "Chocolate Cocoa Base", CrepeCategory.SWEET, "g", 0, 0);
        Ingredient vanillaOatBase = addIng(ing, "sweet_base_oat", "Vanilla Oat Base", CrepeCategory.SWEET, "g", 0, 0);

        // Sweet toppings (can be extras)
        Ingredient strawberry = addIng(ing, "sweet_strawberry", "Fresh Strawberry", CrepeCategory.SWEET, "g", 60, 8000);
        Ingredient banana = addIng(ing, "sweet_banana", "Sliced Banana", CrepeCategory.SWEET, "g", 70, 6000);
        Ingredient blueberry = addIng(ing, "sweet_blueberry", "Blueberry Compote", CrepeCategory.SWEET, "g", 50, 9000);
        Ingredient nutella = addIng(ing, "sweet_nutella", "Nutella Hazelnut Spread", CrepeCategory.SWEET, "g", 40, 10000);
        Ingredient mascarpone = addIng(ing, "sweet_mascarpone", "Mascarpone Cream", CrepeCategory.SWEET, "g", 45, 9000);
        Ingredient walnuts = addIng(ing, "sweet_walnuts", "Toasted Walnuts", CrepeCategory.SWEET, "g", 25, 7000);
        Ingredient whippedCream = addIng(ing, "sweet_whipped_cream", "Whipped Cream", CrepeCategory.SWEET, "g", 30, 5000);
        Ingredient oreo = addIng(ing, "sweet_oreo", "Crushed Oreo", CrepeCategory.SWEET, "g", 30, 6000);

        // Sweet sauces (no extras)
        Ingredient mapleSyrup = addIng(ing, "sweet_sauce_maple", "Maple Syrup", CrepeCategory.SWEET, "ml", 0, 0);
        Ingredient chocoSauce = addIng(ing, "sweet_sauce_chocolate", "Belgian Chocolate Sauce", CrepeCategory.SWEET, "ml", 0, 0);
        Ingredient caramelSauce = addIng(ing, "sweet_sauce_caramel", "Salted Caramel Sauce", CrepeCategory.SWEET, "ml", 0, 0);
        Ingredient berryCoulis = addIng(ing, "sweet_sauce_berry", "Berry Coulis", CrepeCategory.SWEET, "ml", 0, 0);

        // Savory bases (no extras)
        Ingredient savoryBatter = addIng(ing, "savory_base_classic", "Classic Savory Batter", CrepeCategory.SAVORY, "g", 0, 0);
        Ingredient buckwheatBase = addIng(ing, "savory_base_buckwheat", "Buckwheat Galette Base", CrepeCategory.SAVORY, "g", 0, 0);
        Ingredient spinachBase = addIng(ing, "savory_base_spinach", "Spinach Herb Base", CrepeCategory.SAVORY, "g", 0, 0);

        // Savory toppings (can be extras)
        Ingredient smokedChicken = addIng(ing, "savory_chicken", "Smoked Chicken", CrepeCategory.SAVORY, "g", 60, 12000);
        Ingredient smokedSalmon = addIng(ing, "savory_salmon", "Smoked Salmon", CrepeCategory.SAVORY, "g", 50, 18000);
        Ingredient mozzarella = addIng(ing, "savory_mozzarella", "Mozzarella Cheese", CrepeCategory.SAVORY, "g", 45, 9000);
        Ingredient cheddar = addIng(ing, "savory_cheddar", "Cheddar Cheese", CrepeCategory.SAVORY, "g", 45, 9000);
        Ingredient mushrooms = addIng(ing, "savory_mushrooms", "Sauteed Mushrooms", CrepeCategory.SAVORY, "g", 50, 8000);
        Ingredient babySpinach = addIng(ing, "savory_spinach", "Fresh Baby Spinach", CrepeCategory.SAVORY, "g", 30, 5000);
        Ingredient cherryTomatoes = addIng(ing, "savory_tomatoes", "Cherry Tomatoes", CrepeCategory.SAVORY, "g", 40, 6000);
        Ingredient beefBacon = addIng(ing, "savory_bacon", "Crispy Beef Bacon", CrepeCategory.SAVORY, "g", 40, 11000);
        Ingredient redOnion = addIng(ing, "savory_onion", "Red Onion Rings", CrepeCategory.SAVORY, "g", 20, 3000);

        // Savory sauces (no extras)
        Ingredient garlicHerb = addIng(ing, "savory_sauce_garlic", "Garlic Herb Sauce", CrepeCategory.SAVORY, "ml", 0, 0);
        Ingredient sourCreamDill = addIng(ing, "savory_sauce_dill", "Sour Cream & Dill", CrepeCategory.SAVORY, "ml", 0, 0);
        Ingredient chipotleMayo = addIng(ing, "savory_sauce_chipotle", "Spicy Chipotle Mayo", CrepeCategory.SAVORY, "ml", 0, 0);
        Ingredient pestoDrizzle = addIng(ing, "savory_sauce_pesto", "Pesto Drizzle", CrepeCategory.SAVORY, "ml", 0, 0);

        // Sweet build-your-own
        byo.add(new IngredientPortion(buttermilkBase, IngredientRole.BASE, 120, 18000));
        byo.add(new IngredientPortion(cocoaBase, IngredientRole.BASE, 120, 20000));
        byo.add(new IngredientPortion(vanillaOatBase, IngredientRole.BASE, 120, 21000));

        byo.add(new IngredientPortion(nutella, IngredientRole.MAIN_FILLING, 50, 14000));
        byo.add(new IngredientPortion(mascarpone, IngredientRole.MAIN_FILLING, 55, 13000));
        byo.add(new IngredientPortion(strawberry, IngredientRole.MAIN_FILLING, 80, 12000));
        byo.add(new IngredientPortion(blueberry, IngredientRole.MAIN_FILLING, 70, 13000));

        byo.add(new IngredientPortion(strawberry, IngredientRole.ADD_ON, 60, 8000));
        byo.add(new IngredientPortion(banana, IngredientRole.ADD_ON, 70, 6000));
        byo.add(new IngredientPortion(blueberry, IngredientRole.ADD_ON, 50, 9000));
        byo.add(new IngredientPortion(walnuts, IngredientRole.ADD_ON, 25, 7000));
        byo.add(new IngredientPortion(whippedCream, IngredientRole.ADD_ON, 30, 5000));
        byo.add(new IngredientPortion(oreo, IngredientRole.ADD_ON, 30, 6000));

        byo.add(new IngredientPortion(mapleSyrup, IngredientRole.SAUCE, 30, 5000));
        byo.add(new IngredientPortion(chocoSauce, IngredientRole.SAUCE, 30, 6000));
        byo.add(new IngredientPortion(caramelSauce, IngredientRole.SAUCE, 30, 6000));
        byo.add(new IngredientPortion(berryCoulis, IngredientRole.SAUCE, 30, 5500));

        // Savory build-your-own
        byo.add(new IngredientPortion(savoryBatter, IngredientRole.BASE, 120, 18000));
        byo.add(new IngredientPortion(buckwheatBase, IngredientRole.BASE, 120, 22000));
        byo.add(new IngredientPortion(spinachBase, IngredientRole.BASE, 120, 21000));

        byo.add(new IngredientPortion(smokedChicken, IngredientRole.MAIN_FILLING, 80, 18000));
        byo.add(new IngredientPortion(smokedSalmon, IngredientRole.MAIN_FILLING, 70, 26000));
        byo.add(new IngredientPortion(mozzarella, IngredientRole.MAIN_FILLING, 70, 14000));
        byo.add(new IngredientPortion(beefBacon, IngredientRole.MAIN_FILLING, 60, 17000));

        byo.add(new IngredientPortion(mozzarella, IngredientRole.ADD_ON, 45, 9000));
        byo.add(new IngredientPortion(cheddar, IngredientRole.ADD_ON, 45, 9000));
        byo.add(new IngredientPortion(mushrooms, IngredientRole.ADD_ON, 50, 8000));
        byo.add(new IngredientPortion(babySpinach, IngredientRole.ADD_ON, 30, 5000));
        byo.add(new IngredientPortion(cherryTomatoes, IngredientRole.ADD_ON, 40, 6000));
        byo.add(new IngredientPortion(redOnion, IngredientRole.ADD_ON, 20, 3000));

        byo.add(new IngredientPortion(garlicHerb, IngredientRole.SAUCE, 30, 5000));
        byo.add(new IngredientPortion(sourCreamDill, IngredientRole.SAUCE, 30, 5000));
        byo.add(new IngredientPortion(chipotleMayo, IngredientRole.SAUCE, 30, 5500));
        byo.add(new IngredientPortion(pestoDrizzle, IngredientRole.SAUCE, 25, 6500));

        // Sweet recipes
        addRecipe(rec, new Recipe(
                "RM-01",
                "Berry Mascarpone Stack",
                CrepeCategory.SWEET,
                48000,
                List.of(
                        new IngredientPortion(buttermilkBase, IngredientRole.CORE, 120, 0),
                        new IngredientPortion(mascarpone, IngredientRole.CORE, 50, 0),
                        new IngredientPortion(strawberry, IngredientRole.CORE, 70, 0)
                ),
                List.of(
                        new IngredientPortion(walnuts, IngredientRole.OPTIONAL, 20, 0),
                        new IngredientPortion(whippedCream, IngredientRole.OPTIONAL, 30, 0)
                ),
                new IngredientPortion(berryCoulis, IngredientRole.FIXED_SAUCE, 30, 0)
        ));

        addRecipe(rec, new Recipe(
                "RM-02",
                "Nutella Banana Classic",
                CrepeCategory.SWEET,
                44000,
                List.of(
                        new IngredientPortion(buttermilkBase, IngredientRole.CORE, 120, 0),
                        new IngredientPortion(nutella, IngredientRole.CORE, 45, 0),
                        new IngredientPortion(banana, IngredientRole.CORE, 80, 0)
                ),
                List.of(
                        new IngredientPortion(oreo, IngredientRole.OPTIONAL, 25, 0),
                        new IngredientPortion(whippedCream, IngredientRole.OPTIONAL, 30, 0)
                ),
                new IngredientPortion(chocoSauce, IngredientRole.FIXED_SAUCE, 30, 0)
        ));

        addRecipe(rec, new Recipe(
                "RM-03",
                "Choco-Blueberry Velvet",
                CrepeCategory.SWEET,
                46000,
                List.of(
                        new IngredientPortion(cocoaBase, IngredientRole.CORE, 120, 0),
                        new IngredientPortion(blueberry, IngredientRole.CORE, 60, 0)
                ),
                List.of(
                        new IngredientPortion(mascarpone, IngredientRole.OPTIONAL, 40, 0),
                        new IngredientPortion(walnuts, IngredientRole.OPTIONAL, 20, 0)
                ),
                new IngredientPortion(mapleSyrup, IngredientRole.FIXED_SAUCE, 30, 0)
        ));

        // Savory recipes
        addRecipe(rec, new Recipe(
                "RM-04",
                "Smoked Salmon & Dill Crepe",
                CrepeCategory.SAVORY,
                64000,
                List.of(
                        new IngredientPortion(buckwheatBase, IngredientRole.CORE, 120, 0),
                        new IngredientPortion(smokedSalmon, IngredientRole.CORE, 60, 0),
                        new IngredientPortion(babySpinach, IngredientRole.CORE, 30, 0)
                ),
                List.of(
                        new IngredientPortion(redOnion, IngredientRole.OPTIONAL, 20, 0),
                        new IngredientPortion(cherryTomatoes, IngredientRole.OPTIONAL, 35, 0)
                ),
                new IngredientPortion(sourCreamDill, IngredientRole.FIXED_SAUCE, 30, 0)
        ));

        addRecipe(rec, new Recipe(
                "RM-05",
                "Chicken Mushroom Melt",
                CrepeCategory.SAVORY,
                52000,
                List.of(
                        new IngredientPortion(savoryBatter, IngredientRole.CORE, 120, 0),
                        new IngredientPortion(smokedChicken, IngredientRole.CORE, 70, 0),
                        new IngredientPortion(mozzarella, IngredientRole.CORE, 50, 0)
                ),
                List.of(
                        new IngredientPortion(mushrooms, IngredientRole.OPTIONAL, 45, 0),
                        new IngredientPortion(cherryTomatoes, IngredientRole.OPTIONAL, 35, 0)
                ),
                new IngredientPortion(garlicHerb, IngredientRole.FIXED_SAUCE, 30, 0)
        ));

        addRecipe(rec, new Recipe(
                "RM-06",
                "Crispy Bacon & Cheddar",
                CrepeCategory.SAVORY,
                54000,
                List.of(
                        new IngredientPortion(spinachBase, IngredientRole.CORE, 120, 0),
                        new IngredientPortion(beefBacon, IngredientRole.CORE, 50, 0),
                        new IngredientPortion(cheddar, IngredientRole.CORE, 50, 0)
                ),
                List.of(
                        new IngredientPortion(mushrooms, IngredientRole.OPTIONAL, 40, 0),
                        new IngredientPortion(redOnion, IngredientRole.OPTIONAL, 20, 0)
                ),
                new IngredientPortion(chipotleMayo, IngredientRole.FIXED_SAUCE, 30, 0)
        ));

        return new MenuCatalog(rec, ing, byo);
    }

    private static Ingredient addIng(Map<String, Ingredient> map, String id, String name,
                                     CrepeCategory category, String unit,
                                     int extraQuantity, int extraPrice) {
        Ingredient i = new Ingredient(id, name, category, unit, extraQuantity, extraPrice);
        map.put(id, i);
        return i;
    }

    private static void addRecipe(Map<String, Recipe> map, Recipe recipe) {
        map.put(recipe.getId(), recipe);
    }

    public List<Recipe> getRecipes() {
        return List.copyOf(recipes.values());
    }

    public Recipe getRecipe(String id) {
        Recipe r = recipes.get(id);
        if (r == null) {
            throw new BusinessRuleException("Unknown recipe ID: " + id);
        }
        return r;
    }

    public Ingredient getIngredient(String id) {
        Ingredient i = ingredients.get(id);
        if (i == null) {
            throw new BusinessRuleException("Unknown ingredient ID: " + id);
        }
        return i;
    }

    public List<IngredientPortion> getByoOptions(IngredientRole r, CrepeCategory c) {
        List<IngredientPortion> result = new ArrayList<>();
        for (IngredientPortion p : byoOptions) {
            if (p.getRole() == r && p.getIngredient().getCategory() == c) {
                result.add(p);
            }
        }
        return Collections.unmodifiableList(result);
    }

    public IngredientPortion getByoOption(IngredientRole r, String ingredientId) {
        for (IngredientPortion p : byoOptions) {
            if (p.getRole() == r && p.getIngredient().getId().equals(ingredientId)) {
                return p;
            }
        }
        throw new BusinessRuleException("No Build-Your-Own option found for role "
                + (r == null ? "none" : r.getLabel()) + " and ingredient " + ingredientId);
    }

    public List<Ingredient> getExtraOptions(CrepeCategory c) {
        List<Ingredient> result = new ArrayList<>();
        for (Ingredient i : ingredients.values()) {
            if (i.getCategory() == c && i.isExtraAllowed()) {
                result.add(i);
            }
        }
        return Collections.unmodifiableList(result);
    }
}
