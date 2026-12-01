package crepe.product;

public enum IngredientRole {
    BASE("Base"),
    MAIN_FILLING("Main Filling"),
    ADD_ON("Add-On"),
    SAUCE("Sauce"),
    CORE("Core"),
    OPTIONAL("Optional"),
    FIXED_SAUCE("Fixed Sauce"),
    EXTRA("Extra");

    private final String label;

    IngredientRole(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
