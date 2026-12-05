package crepe.order;

public enum OrderStatus {
    DRAFT("Draft"),
    PENDING_PAYMENT("Pending Payment"),
    CONFIRMED("Confirmed"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
