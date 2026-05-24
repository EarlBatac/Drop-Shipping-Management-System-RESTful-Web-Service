package com.example.drop.shipping.Service;

import com.example.drop.shipping.Exceptions.NotFoundException;
import com.example.drop.shipping.Model.Customer;
import com.example.drop.shipping.Model.Order;
import com.example.drop.shipping.Model.OrderStatus;
import com.example.drop.shipping.Model.Product;
import com.example.drop.shipping.Repository.CustomerRepository;
import com.example.drop.shipping.Repository.OrderRepository;
import com.example.drop.shipping.Repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class OperatorService {
    private final ProductRepository productRepo;
    private final OrderRepository orderRepo;
    private final CustomerRepository customerRepo;

    public OperatorService(ProductRepository productRepo, OrderRepository orderRepo, CustomerRepository customerRepo) {
        this.productRepo = productRepo;
        this.orderRepo = orderRepo;
        this.customerRepo = customerRepo;
    }

    public Product updateRetailPrice(String productId, double newPrice) {
        Product p = productRepo.findById(productId);
        if (p == null) throw new NotFoundException("Product not found");
        p.setRetailPriceGbp(newPrice);
        productRepo.save(p);
        return p;
    }

    
    public Map<String, Double> customerTotalValues() {
        Map<String, Double> totals = new HashMap<>();

        for (Order o : orderRepo.findAll()) {
            if (o.getStatus() == OrderStatus.CANCELLED) continue;
            Product p = productRepo.findById(o.getProductId());
            if (p == null) continue; 
            double unitPrice = p.getRetailPriceGbp();
            double value = unitPrice * o.getQuantity();
            totals.merge(o.getCustomerId(), value, Double::sum);
        }
        return totals;
    }
}
