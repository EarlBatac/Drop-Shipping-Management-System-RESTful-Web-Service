package com.example.drop.shipping.Controller;

import com.example.drop.shipping.Exceptions.BadRequestException;
import com.example.drop.shipping.Model.Order;
import com.example.drop.shipping.Model.Product;
import com.example.drop.shipping.Service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collection;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class CustomerController {
    private final OrderService orderService;

    public CustomerController(OrderService orderService) { this.orderService = orderService; }

    @GetMapping("/products")
    public Collection<Product> listProducts() {
        return orderService.listProducts();
    }

    public static class OrderRequest {
        public String customerId;
        public String productId;
        public int quantity;
    }

    @PostMapping("/orders")
    public ResponseEntity<Order> placeOrder(@RequestBody OrderRequest req) {
        if (req.customerId == null || req.productId == null) throw new BadRequestException("Missing fields");
        Order o = orderService.placeOrder(req.customerId, req.productId, req.quantity);
        return ResponseEntity.ok(o);
    }

    @GetMapping("/orders/customer/{customerId}")
    public Collection<Order> getOrdersForCustomer(@PathVariable String customerId) {
        return orderService.getOrdersForCustomer(customerId);
    }

    @DeleteMapping("/orders/{orderId}/customer/{customerId}")
    public ResponseEntity<Map<String,String>> cancelOrder(@PathVariable String orderId, @PathVariable String customerId) {
        orderService.cancelOrder(orderId, customerId);
        return ResponseEntity.ok(Map.of("status","cancelled"));
    }
}