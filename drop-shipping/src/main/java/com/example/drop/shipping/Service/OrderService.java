package com.example.drop.shipping.Service;

import com.example.drop.shipping.Exceptions.BadRequestException;
import com.example.drop.shipping.Exceptions.NotFoundException;
import com.example.drop.shipping.Model.*;
import com.example.drop.shipping.Repository.*;
import com.example.drop.shipping.Wholesale.WholesaleClient;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collection;
import java.util.Map;

@Service
public class OrderService {
    private final OrderRepository orderRepo;
    private final ProductRepository productRepo;
    private final CustomerRepository customerRepo;
    private final WholesaleClient wholesaleClient;

    public OrderService(OrderRepository orderRepo,
                        ProductRepository productRepo,
                        CustomerRepository customerRepo,
                        WholesaleClient wholesaleClient) {
        this.orderRepo = orderRepo;
        this.productRepo = productRepo;
        this.customerRepo = customerRepo;
        this.wholesaleClient = wholesaleClient;
    }

   
    public Collection<Product> listProducts() {
        return productRepo.findAll().values();
    }

    
    public Order placeOrder(String customerId, String productId, int quantity) {
        if (quantity <= 0) throw new BadRequestException("Quantity must be positive");

        
        Customer customer = customerRepo.findById(customerId);
        if (customer == null) throw new NotFoundException("Customer not found: " + customerId);

        Product product = productRepo.findById(productId);
        if (product == null) throw new NotFoundException("Product not found: " + productId);

        
        Map wholesale = wholesaleClient.getProduct(productId);
        if (wholesale == null) {
            Order o = new Order(productId, product.getDescription(), quantity, customerId, product.getRetailPriceGbp());
            o.setStatus(OrderStatus.OUT_OF_STOCK);
            return orderRepo.save(o);
        }

        
        Integer inStock = null;
        Double wholesalePrice = null;
        try {
            Object stockObj = wholesale.get("in_stock");
            if (stockObj instanceof Number) inStock = ((Number) stockObj).intValue();

            Object priceObj = wholesale.get("price");
            if (priceObj instanceof Number) wholesalePrice = ((Number) priceObj).doubleValue();
        } catch (Exception e) {
           
            inStock = null;
            wholesalePrice = null;
        }

        
        if (wholesalePrice != null) product.setWholesalePriceGbp(wholesalePrice);
        if (inStock != null) product.setInStock(inStock);
        productRepo.save(product);

       
        if (inStock == null || wholesalePrice == null) {
            Order o = new Order(productId, product.getDescription(), quantity, customerId, product.getRetailPriceGbp());
            o.setStatus(OrderStatus.OUT_OF_STOCK);
            return orderRepo.save(o);
        }

        
        if (inStock < quantity) {
            Order o = new Order(productId, product.getDescription(), quantity, customerId, product.getRetailPriceGbp());
            o.setStatus(OrderStatus.OUT_OF_STOCK);
            return orderRepo.save(o);
        }

        
        double unitRetail = product.getRetailPriceGbp();
        if (wholesalePrice > unitRetail) { 
            Order o = new Order(productId, product.getDescription(), quantity, customerId, unitRetail);
            o.setStatus(OrderStatus.OUT_OF_STOCK);
            return orderRepo.save(o);
        }

        
        Order o = new Order(productId, product.getDescription(), quantity, customerId, unitRetail);
        o.setStatus(OrderStatus.NEW); 
        return orderRepo.save(o);
    }

    public Collection<Order> getOrdersForCustomer(String customerId) {
        Customer c = customerRepo.findById(customerId);
        if (c == null) throw new NotFoundException("Customer not found");
        return orderRepo.findByCustomerId(customerId);
    }

    public void cancelOrder(String orderId, String customerId) {
        Order o = orderRepo.findById(orderId).orElseThrow(() -> new NotFoundException("Order not found"));
        if (!o.getCustomerId().equals(customerId)) throw new BadRequestException("Order does not belong to this customer");
        //if (o.getStatus() == OrderStatus.SHIPPED) throw new BadRequestException("Cannot cancel shipped order");
        o.setStatus(OrderStatus.CANCELLED);
        orderRepo.save(o);
    }

    
    public Collection<Order> listAllOrders() {
        return orderRepo.findAll();
    }

    public Order updateOrderStatus(String orderId, OrderStatus newStatus) {
        Order o = orderRepo.findById(orderId).orElseThrow(() -> new NotFoundException("Order not found"));
        o.setStatus(newStatus);
        if (newStatus == OrderStatus.SHIPPED) o.setShippedAt(Instant.now());
        orderRepo.save(o);
        return o;
    }
}
