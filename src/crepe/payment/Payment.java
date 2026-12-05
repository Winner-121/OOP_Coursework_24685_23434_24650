package crepe.payment;

import crepe.exception.BusinessRuleException;

import java.time.LocalDateTime;

/** One payment or refund. */
public class Payment {
    private final int amount;
    private final PaymentMethodType methodType;
    private final PaymentStatus outcome;
    private final LocalDateTime timestamp;

    public Payment(int amount, PaymentMethodType type, PaymentStatus outcome) {
        this(amount, type, outcome, LocalDateTime.now());
    }

    public Payment(int amount, PaymentMethodType type, PaymentStatus outcome, LocalDateTime timestamp) {
        if (amount <= 0) {
            throw new BusinessRuleException("Payment amount must be positive.");
        }
        if (type == null) {
            throw new BusinessRuleException("Payment method type cannot be null.");
        }
        if (outcome == null) {
            throw new BusinessRuleException("Payment outcome cannot be null.");
        }
        if (timestamp == null) {
            throw new BusinessRuleException("Payment timestamp cannot be null.");
        }
        this.amount = amount;
        this.methodType = type;
        this.outcome = outcome;
        this.timestamp = timestamp;
    }

    public int getAmount() {
        return amount;
    }

    public PaymentMethodType getMethodType() {
        return methodType;
    }

    public PaymentStatus getOutcome() {
        return outcome;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public boolean isSuccessful() {
        return outcome == PaymentStatus.PAID;
    }
}
