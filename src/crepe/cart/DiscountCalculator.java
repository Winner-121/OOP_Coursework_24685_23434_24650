package crepe.cart;

import crepe.exception.BusinessRuleException;

/** 10% off from 150,000 UZS, rounded down. */
public class DiscountCalculator {
    private static final int THRESHOLD = 150000;
    private static final int RATE_PERCENT = 10;

    public int calculateDiscount(int subtotal) {
        if (subtotal < 0) {
            throw new BusinessRuleException("Subtotal cannot be negative.");
        }
        if (subtotal < THRESHOLD) {
            return 0;
        }
        return (int) (((long) subtotal * RATE_PERCENT) / 100L);
    }

    public int calculateTotal(int subtotal) {
        return subtotal - calculateDiscount(subtotal);
    }
}
