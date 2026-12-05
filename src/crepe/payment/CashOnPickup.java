package crepe.payment;

import crepe.exception.BusinessRuleException;

/** Cash paid at pickup. */
public class CashOnPickup implements PaymentMethod {
    @Override
    public PaymentMethodType getType() {
        return PaymentMethodType.CASH_ON_PICKUP;
    }

    @Override
    public boolean isPaidAtCheckout() {
        return false;
    }

    @Override
    public Payment pay(int amount) {
        if (amount <= 0) {
            throw new BusinessRuleException("Cash payment amount must be positive.");
        }
        return new Payment(amount, PaymentMethodType.CASH_ON_PICKUP, PaymentStatus.PAID);
    }
}
