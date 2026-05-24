package com.example.drop.shipping.Repository;

import com.example.drop.shipping.Model.Product;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Repository
public class ProductRepository {

    
    private final Map<String, Product> products = new ConcurrentHashMap<>();
    private final AtomicInteger idCounter;

    public ProductRepository() {

        
        Product p1 = new Product("1", "two-speed power drill 400W", 199.99, "QR4P6EEX");
        Product p2 = new Product("2", "claw hammer 16oz", 14.95, "HAMMER001");
        Product p3 = new Product("3", "hand saw 20in", 24.50, "SAW002");

        products.put(p1.getId(), p1);
        products.put(p2.getId(), p2);
        products.put(p3.getId(), p3);

        
        int max = products.keySet().stream()
                .mapToInt(k -> {
                    try { return Integer.parseInt(k); }
                    catch (Exception e) { return 0; }
                })
                .max()
                .orElse(0);
        idCounter = new AtomicInteger(max + 1);
    }

    public Map<String, Product> findAll() {
        return products;
    }

    public Product findById(String id) {
        return products.get(id);
    }

    public void save(Product product) {
        
        if (product.getId() == null || product.getId().trim().isEmpty()) {
            product.setId(String.valueOf(idCounter.getAndIncrement()));
        }
        products.put(product.getId(), product);
    }
}
