package crepe.product;

public enum CrepeType {
    READY_MADE("Ready-Made"),
    CUSTOM("Custom");

    private final String label;

    CrepeType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
