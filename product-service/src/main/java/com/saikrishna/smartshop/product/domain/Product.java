package com.saikrishna.smartshop.product.domain;

import com.saikrishna.smartshop.common.ProductView;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String brand;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    private int stock;

    private double rating;

    private Instant updatedAt = Instant.now();

    @Version
    private long version;

    protected Product() {
    }

    public Product(String name, String brand, String category, String description, BigDecimal price, int stock,
                   double rating) {
        this.name = name;
        this.brand = brand;
        this.category = category;
        this.description = description;
        this.price = price;
        this.stock = stock;
        this.rating = rating;
    }

    public void update(String name, String brand, String category, String description, BigDecimal price, int stock,
                       double rating) {
        this.name = name;
        this.brand = brand;
        this.category = category;
        this.description = description;
        this.price = price;
        this.stock = stock;
        this.rating = rating;
        this.updatedAt = Instant.now();
    }

    /** Stock never goes below zero; overselling is checked by order-service before the order is placed. */
    public void decreaseStock(int quantity) {
        this.stock = Math.max(0, this.stock - quantity);
        this.updatedAt = Instant.now();
    }

    /** The text that gets embedded. Name and brand first: they carry the most meaning for search. */
    public String searchText() {
        return name + ". Brand: " + brand + ". Category: " + category + ". " + description;
    }

    public ProductView toView() {
        return new ProductView(id, name, brand, category, description, price, stock, rating);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getBrand() {
        return brand;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public int getStock() {
        return stock;
    }

    public double getRating() {
        return rating;
    }
}
