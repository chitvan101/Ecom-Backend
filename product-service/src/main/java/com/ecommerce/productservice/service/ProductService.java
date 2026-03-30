package com.ecommerce.productservice.service;

import com.ecommerce.productservice.entity.Product;
import com.ecommerce.productservice.exception.*;
import com.ecommerce.productservice.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductService {

    private final ProductRepository productRepository;

    public List<Product> getAllProducts() {
        log.debug("Fetching all products");
        List<Product> products = productRepository.findAll();
        log.info("Found {} products", products.size());
        return products;
    }

    public Product getById(Long id) {
        log.debug("Fetching product with id: {}", id);
        return productRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Product not found with id: {}", id);
                    return new ProductNotFoundException(id);
                });
    }

    public Product create(Product product) {
        log.info("Creating new product: {}", product.getName());
        Product saved = productRepository.save(product);
        log.info("Product created with id: {}", saved.getId());
        return saved;
    }

    public Product update(Long id, Product updated) {
        log.info("Updating product with id: {}", id);
        Product existing = getById(id);
        existing.setName(updated.getName());
        existing.setDescription(updated.getDescription());
        existing.setPrice(updated.getPrice());
        existing.setStockQuantity(updated.getStockQuantity());
        existing.setCategory(updated.getCategory());
        Product saved = productRepository.save(existing);
        log.info("Product updated successfully: id={}", id);
        return saved;
    }

    public void delete(Long id) {
        log.info("Deleting product with id: {}", id);
        getById(id);
        productRepository.deleteById(id);
        log.info("Product deleted: id={}", id);
    }

    @Transactional
    public void reduceStock(Long id, int quantity) {
        log.info("Reducing stock for product id={} by {}", id, quantity);
        Product p = getById(id);
        if (p.getStockQuantity() < quantity) {
            log.error("Insufficient stock for product: {} (available={}, requested={})",
                    p.getName(), p.getStockQuantity(), quantity);
            throw new InsufficientStockException("Insufficient stock for product: " + p.getName());
        }
        p.setStockQuantity(p.getStockQuantity() - quantity);
        productRepository.save(p);
        log.info("Stock reduced. Product: {}, remaining stock: {}", p.getName(), p.getStockQuantity());
    }

    public List<Product> searchByName(String name) {
        log.debug("Searching products by name: {}", name);
        return productRepository.findByNameContainingIgnoreCase(name);
    }

    public List<Product> getByCategory(String category) {
        log.debug("Fetching products in category: {}", category);
        return productRepository.findByCategory(category);
    }
}
