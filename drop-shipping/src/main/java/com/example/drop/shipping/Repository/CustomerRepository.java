package com.example.drop.shipping.Repository;

import com.example.drop.shipping.Model.Customer;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class CustomerRepository {

    private final Map<String, Customer> customers = new ConcurrentHashMap<>();

    public CustomerRepository() {
        
        Customer c1 = new Customer("CUST01", "Alice Brown", "alice@example.com", "12 Maple Street, London");
        Customer c2 = new Customer("CUST02", "John Smith", "john@example.com", "88 Rose Avenue, Bristol");
        Customer c3 = new Customer("CUST03", "Earl Batac", "earl@example.com", "Sharjah, UAE");

        customers.put(c1.getId(), c1);
        customers.put(c2.getId(), c2);
        customers.put(c3.getId(), c3);
    }

    public Map<String, Customer> findAll() {
        return customers;
    }

    public Customer findById(String id) {
        return customers.get(id);
    }
}