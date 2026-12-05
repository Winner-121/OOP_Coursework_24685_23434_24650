package crepe.order;

import crepe.exception.BusinessRuleException;
import crepe.persistence.OrderRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** All orders, kept in memory and saved to storage. */
public class OrderHistory {
    private final OrderRepository repository;
    private final List<Order> orders = new ArrayList<>();

    public OrderHistory(OrderRepository repository) {
        if (repository == null) {
            throw new BusinessRuleException("Order repository cannot be null.");
        }
        this.repository = repository;
    }

    public void load() {
        orders.clear();
        orders.addAll(repository.findAll());
    }

    public void add(Order order) {
        if (order == null) {
            throw new BusinessRuleException("Order cannot be null.");
        }
        orders.add(order);
        repository.save(order);
    }

    public void update(Order order) {
        if (order == null) {
            throw new BusinessRuleException("Order cannot be null.");
        }
        boolean found = false;
        for (int i = 0; i < orders.size(); i++) {
            if (orders.get(i).getOrderId().equals(order.getOrderId())) {
                orders.set(i, order);
                found = true;
                break;
            }
        }
        if (!found) {
            orders.add(order);
        }
        repository.save(order);
    }

    public Optional<Order> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        for (Order order : orders) {
            if (order.getOrderId().equals(id)) {
                return Optional.of(order);
            }
        }
        return Optional.empty();
    }

    public List<Order> getAll() {
        return Collections.unmodifiableList(orders);
    }

    public List<Order> getActive() {
        List<Order> active = new ArrayList<>();
        for (Order order : orders) {
            if (order.getStatus() != OrderStatus.COMPLETED
                    && order.getStatus() != OrderStatus.CANCELLED) {
                active.add(order);
            }
        }
        return Collections.unmodifiableList(active);
    }

    public String nextOrderId() {
        int maxNumber = 0;
        for (Order order : orders) {
            String id = order.getOrderId();
            if (id != null && id.startsWith("ORD-")) {
                try {
                    int n = Integer.parseInt(id.substring(4));
                    if (n > maxNumber) {
                        maxNumber = n;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return String.format("ORD-%04d", maxNumber + 1);
    }
}
