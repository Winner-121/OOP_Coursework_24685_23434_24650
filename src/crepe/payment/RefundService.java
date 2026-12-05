package crepe.payment;

import crepe.exception.BusinessRuleException;

/** Refunds paid orders. */
public class RefundService {
    public boolean isRefundable(Payment payment) {
        return payment != null && payment.isSuccessful();
    }

    public Payment refund(Payment payment, int amount) {
        if (!isRefundable(payment)) {
            throw new BusinessRuleException("Only completed payments can be refunded.");
        }
        if (amount <= 0 || amount > payment.getAmount()) {
            throw new BusinessRuleException("Refund amount must be between 1 and " + payment.getAmount() + ".");
        }
        return new Payment(amount, payment.getMethodType(), PaymentStatus.REFUNDED);
    }
}
