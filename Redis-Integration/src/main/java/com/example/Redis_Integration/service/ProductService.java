package com.example.Redis_Integration.service;

import com.example.Redis_Integration.entity.Product;
import com.example.Redis_Integration.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public void createProduct(Product product) {
        productRepository.save(product);
    }

    public List<Product> findAllProducts() {
        return productRepository.findAll();
    }

    public Product findProdById(int id) {
        return productRepository.findById(id).orElseThrow(()->new RuntimeException("Product not found"));
    }

    public void updateProduct(int id, Product product) {

        Optional<Product> ogProd=productRepository.findById(id);
        Product p= ogProd.get();
        p.setName(product.getName());
        p.setPrice(product.getPrice());
        p.setType(product.getType());
        productRepository.save(p);
    }

    public void deleteProduct(int id) {

        productRepository.deleteById(id);

    }
}
