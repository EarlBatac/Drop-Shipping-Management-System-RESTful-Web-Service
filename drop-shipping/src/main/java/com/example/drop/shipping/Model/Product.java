package com.example.drop.shipping.Model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

@JsonPropertyOrder({ "id", "description", "price", "wholesalerId" })
public class Product {
    private String id;                  
    private String description;
    private double retailPriceGbp;
    private Double wholesalePriceGbp;
    private Integer inStock;
    private String wholesalerId;        

    public Product() {}

    
    public Product(String id, String description, double retailPriceGbp, String wholesalerId) {
        this.id = id;
        this.description = description;
        this.retailPriceGbp = retailPriceGbp;
        this.wholesalerId = wholesalerId;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    
    @JsonProperty("price")
    public double getRetailPriceGbp() { return retailPriceGbp; }
    public void setRetailPriceGbp(double retailPriceGbp) { this.retailPriceGbp = retailPriceGbp; }

    public Double getWholesalePriceGbp() { return wholesalePriceGbp; }
    public void setWholesalePriceGbp(Double wholesalePriceGbp) { this.wholesalePriceGbp = wholesalePriceGbp; }

    public Integer getInStock() { return inStock; }
    public void setInStock(Integer inStock) { this.inStock = inStock; }

    @JsonProperty("wholesalerId")
    public String getWholesalerId() { return wholesalerId; }
    public void setWholesalerId(String wholesalerId) { this.wholesalerId = wholesalerId; }
}
