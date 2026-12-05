package crepe.payment;

/** A way to pay. */
public interface PaymentMethod {
    PaymentMethodType getType();

    boolean isPaidAtCheckout();

    Payment pay(int amount);
}
