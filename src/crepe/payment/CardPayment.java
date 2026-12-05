package crepe.payment;

import crepe.exception.BusinessRuleException;

import java.util.Random;

/** Simulated card payment that can fail. */
public class CardPayment implements PaymentMethod {
    private final double successRate;
    private final Random random;

    public CardPayment(double successRate, Random random) {
        if (successRate < 0.0 || successRate > 1.0) {
            throw new BusinessRuleException("Success rate must be between 0.0 and 1.0.");
        }
        if (random == null) {
            throw new BusinessRuleException("Random instance cannot be null.");
        }
        this.successRate = successRate;
        this.random = random;
    }

    @Override
    public PaymentMethodType getType() {
        return PaymentMethodType.CARD;
    }

    @Override
    public boolean isPaidAtCheckout() {
        return true;
    }

    @Override
    public Payment pay(int amount) {
        if (amount <= 0) {
            throw new BusinessRuleException("Card payment amount must be positive.");
        }
        boolean approved = random.nextDouble() < successRate;
        PaymentStatus outcome = approved ? PaymentStatus.PAID : PaymentStatus.FAILED;
        return new Payment(amount, PaymentMethodType.CARD, outcome);
    }
}
