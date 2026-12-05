package crepe.persistence;

import crepe.order.Order;

import java.util.List;
import java.util.Optional;

/** Order storage. */
public interface OrderRepository {
    void save(Order order);

    List<Order> findAll();

    Optional<Order> findById(String id);
}
