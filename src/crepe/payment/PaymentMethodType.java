package crepe.payment;

public enum PaymentMethodType {
    CARD("Card"),
    CASH_ON_PICKUP("Cash on Pickup");

    private final String label;

    PaymentMethodType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
