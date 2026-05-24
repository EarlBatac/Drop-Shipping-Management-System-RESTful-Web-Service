package com.example.drop.shipping.Controller;

import com.example.drop.shipping.Model.Order;
import com.example.drop.shipping.Model.OrderStatus;
import com.example.drop.shipping.Model.Product;
import com.example.drop.shipping.Service.OrderService;
import com.example.drop.shipping.Service.OperatorService;
import org.springframework.web.bind.annotation.*;

import java.util.Collection;
import java.util.Map;

@RestController
@RequestMapping("/api/operator")
public class OperatorController {
    private final OrderService orderService;
    private final OperatorService operatorService;

    public OperatorController(OrderService orderService, OperatorService operatorService) {
        this.orderService = orderService;
        this.operatorService = operatorService;
    }

    @GetMapping("/orders")
    public Collection<Order> listAllOrders() { return orderService.listAllOrders(); }

    
    @PutMapping({"/orders/{orderId}/status", "/orders/{orderId}"})
    public Order updateOrderStatus(@PathVariable String orderId, @RequestBody Map<String,String> body) {
        String status = body.get("status");
        if (status == null) throw new IllegalArgumentException("status required");
        OrderStatus s = OrderStatus.valueOf(status);
        return orderService.updateOrderStatus(orderId, s);
    }

    
    @PutMapping({"/products/{productId}/price", "/products/{productId}"})
    public Product updateProductPrice(@PathVariable String productId, @RequestBody Map<String, Object> body) {
        Object v = body.get("price");
        if (v == null) throw new IllegalArgumentException("price required");
        double price = ((Number)v).doubleValue();
        return operatorService.updateRetailPrice(productId, price);
    }

    @GetMapping("/customers/value")
    public Map<String, Double> customerValues() { return operatorService.customerTotalValues(); }
}
