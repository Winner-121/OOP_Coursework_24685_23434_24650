package crepe.cart;

import crepe.exception.BusinessRuleException;
import crepe.product.CrepeComponent;

/** One crepe in the cart with its undo history. */
public class CartItem {
    private final String id;
    private CrepeComponent component;
    private final UndoManager history;
    private boolean locked;

    public CartItem(String id, CrepeComponent component) {
        if (id == null || id.isBlank()) {
            throw new BusinessRuleException("Cart item ID cannot be blank.");
        }
        if (component == null) {
            throw new BusinessRuleException("Crepe component cannot be null.");
        }
        this.id = id;
        this.component = component;
        this.history = new UndoManager();
        this.locked = false;
    }

    public String getId() {
        return id;
    }

    public CrepeComponent getComponent() {
        return component;
    }

    public void replaceComponent(CrepeComponent c) {
        if (locked) {
            throw new BusinessRuleException("Cart item " + id + " is locked after checkout.");
        }
        if (c == null) {
            throw new BusinessRuleException("Crepe component cannot be null.");
        }
        this.component = c;
    }

    public int getPrice() {
        return component.getPrice();
    }

    public UndoManager getHistory() {
        return history;
    }

    public boolean isLocked() {
        return locked;
    }

    public void lock() {
        this.locked = true;
        this.history.clear();
    }
}
