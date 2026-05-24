package com.example.drop.shipping.Repository;

import com.example.drop.shipping.Model.Order;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Repository
public class OrderRepository {

    private final Map<String, Order> orders = new ConcurrentHashMap<>();
    private final AtomicInteger idCounter;

    public OrderRepository() {
        
        idCounter = new AtomicInteger(1);
        
        ensureNumericIdsIfNeeded();
    }

    private synchronized void ensureNumericIdsIfNeeded() {
        boolean needReindex = orders.keySet().stream()
                .anyMatch(k -> k == null || !k.matches("\\d+"));
        if (!needReindex) {
            
            int max = orders.keySet().stream()
                    .mapToInt(k -> {
                        try { return Integer.parseInt(k); }
                        catch (Exception e) { return 0; }
                    })
                    .max()
                    .orElse(0);
            idCounter.set(Math.max(idCounter.get(), max + 1));
            return;
        }

       
        List<Order> values = new ArrayList<>(orders.values());
        orders.clear();
        int seq = 1;
        for (Order o : values) {
            o.setId(String.valueOf(seq));
            orders.put(o.getId(), o);
            seq++;
        }
        idCounter.set(seq);
    }

    public synchronized Order save(Order order) {
        
        ensureNumericIdsIfNeeded();

        
        if (order.getId() == null || order.getId().trim().isEmpty()) {
            order.setId(String.valueOf(idCounter.getAndIncrement()));
        } else {
            
            try {
                int provided = Integer.parseInt(order.getId());
                idCounter.updateAndGet(curr -> Math.max(curr, provided + 1));
            } catch (NumberFormatException ignored) {
                
                order.setId(String.valueOf(idCounter.getAndIncrement()));
            }
        }
        orders.put(order.getId(), order);
        return order;
    }

    public Optional<Order> findById(String id) {
        
        ensureNumericIdsIfNeeded();
        return Optional.ofNullable(orders.get(id));
    }

    public Collection<Order> findAll() {
        ensureNumericIdsIfNeeded();
        
        return new ArrayList<>(orders.values());
    }

    public Collection<Order> findByCustomerId(String customerId) {
        ensureNumericIdsIfNeeded();
        return orders.values().stream()
                .filter(o -> customerId != null && customerId.equals(o.getCustomerId()))
                .collect(Collectors.toList());
    }

    public void delete(String id) {
        ensureNumericIdsIfNeeded();
        orders.remove(id);
    }
}