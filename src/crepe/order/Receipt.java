package crepe.order;

import crepe.exception.BusinessRuleException;
import crepe.payment.Payment;
import crepe.product.MenuCatalog;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Builds the receipt text. */
public class Receipt {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final Order order;
    private final MenuCatalog catalog;

    public Receipt(Order order, MenuCatalog catalog) {
        if (order == null) {
            throw new BusinessRuleException("Order cannot be null.");
        }
        if (catalog == null) {
            throw new BusinessRuleException("Menu catalog cannot be null.");
        }
        this.order = order;
        this.catalog = catalog;
    }

    public String render() {
        StringBuilder sb = new StringBuilder();
        sb.append("==================================================\n");
        sb.append("               CREPES'HONA RECEIPT                \n");
        sb.append("==================================================\n");
        sb.append("Order ID       : ").append(order.getOrderId()).append('\n');
        sb.append("Created At     : ").append(order.getCreatedAt().format(FORMATTER)).append('\n');
        sb.append("Order Status   : ").append(order.getStatus().getLabel()).append('\n');
        sb.append("Payment Method : ").append(order.getPaymentMethod().getLabel()).append('\n');
        sb.append("Payment Status : ").append(order.getPaymentStatus().getLabel()).append('\n');
        sb.append("--------------------------------------------------\n");

        int index = 1;
        for (OrderItem item : order.getItems()) {
            sb.append(index++).append(". ").append(item.getCrepeName())
              .append(" [").append(item.getCategory().getLabel())
              .append(" | ").append(item.getType().getLabel()).append("]")
              .append(" - ").append(item.getPrice()).append(" UZS\n");
            for (IngredientLine line : item.getLines()) {
                sb.append("   - ").append(line.getRole().getLabel()).append(": ")
                  .append(line.getIngredientName())
                  .append(" (").append(line.getQuantity()).append(" ").append(line.getUnit()).append(")");
                if (line.getPrice() > 0) {
                    sb.append(" [").append(line.getPrice()).append(" UZS]");
                }
                sb.append('\n');
            }
            if (!item.getRemovedOptionalIds().isEmpty()) {
                List<String> removedNames = new ArrayList<>();
                for (String id : item.getRemovedOptionalIds()) {
                    removedNames.add(catalog.getIngredient(id).getName());
                }
                sb.append("   * Removed ingredients: ")
                  .append(String.join(", ", removedNames)).append('\n');
            }
        }

        sb.append("--------------------------------------------------\n");
        sb.append("Subtotal       : ").append(order.getSubtotal()).append(" UZS\n");
        if (order.getDiscount() > 0) {
            sb.append("Discount (10%) : -").append(order.getDiscount()).append(" UZS\n");
        }
        sb.append("TOTAL          : ").append(order.getTotal()).append(" UZS\n");

        if (!order.getPayments().isEmpty()) {
            sb.append("--------------------------------------------------\n");
            sb.append("Transactions:\n");
            for (Payment p : order.getPayments()) {
                sb.append("  * ").append(p.getTimestamp().format(FORMATTER))
                  .append(" | ").append(p.getMethodType().getLabel())
                  .append(" | ").append(p.getOutcome().getLabel())
                  .append(" | ").append(p.getAmount()).append(" UZS\n");
            }
        }
        sb.append("==================================================");
        return sb.toString();
    }
}
