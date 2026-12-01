package crepe.product;

public enum CrepeCategory {
    SWEET("Sweet"),
    SAVORY("Savory");

    private final String label;

    CrepeCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
