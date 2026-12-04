package crepe.cart;

import crepe.exception.BusinessRuleException;
import crepe.product.CrepeComponent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Items waiting for checkout. */
public class Cart {
    private final List<CartItem> items = new ArrayList<>();
    private final DiscountCalculator discountCalculator = new DiscountCalculator();
    private int nextItemNumber = 1;

    public CartItem addCrepe(CrepeComponent p) {
        if (p == null) {
            throw new BusinessRuleException("Cannot add a null crepe to the cart.");
        }
        String itemId = "ITEM-" + nextItemNumber++;
        CartItem item = new CartItem(itemId, p);
        items.add(item);
        return item;
    }

    public void removeItem(String itemId) {
        CartItem target = findItem(itemId);
        target.getHistory().clear();
        items.remove(target);
    }

    public CartItem findItem(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            throw new BusinessRuleException("Cart item ID cannot be blank.");
        }
        for (CartItem item : items) {
            if (item.getId().equals(itemId)) {
                return item;
            }
        }
        throw new BusinessRuleException("Cart item not found: " + itemId);
    }

    public List<CartItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public int getSubtotal() {
        int sum = 0;
        for (CartItem item : items) {
            sum += item.getPrice();
        }
        return sum;
    }

    public int getDiscount() {
        return discountCalculator.calculateDiscount(getSubtotal());
    }

    public int getTotal() {
        return discountCalculator.calculateTotal(getSubtotal());
    }

    public void completeCheckout() {
        for (CartItem item : items) {
            item.lock();
        }
        items.clear();
    }
}
