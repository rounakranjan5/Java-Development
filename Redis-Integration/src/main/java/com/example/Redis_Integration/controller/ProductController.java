package com.example.Redis_Integration.controller;

import com.example.Redis_Integration.entity.Product;
import com.example.Redis_Integration.service.ProductService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/product")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public ResponseEntity<List<Product>> getAllproducts(){
        return ResponseEntity.ok(productService.findAllProducts());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Product> getProductById(@PathVariable int id){
        return ResponseEntity.ok(productService.findProdById(id));
    }

    @PostMapping
    public ResponseEntity<String> createProduct(@RequestBody Product product){
        productService.createProduct(product);
        return ResponseEntity.ok("Product created successfully !");
    }

    @PutMapping("/{id}")
    public ResponseEntity<String> updateProduct(@RequestBody Product product,@PathVariable int id){
        productService.updateProduct(id,product);
        return ResponseEntity.ok("Product updated successfully !");
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteProduct(@PathVariable int id){
        productService.deleteProduct(id);
        return ResponseEntity.ok("Product deleted successfully !");
    }

}
