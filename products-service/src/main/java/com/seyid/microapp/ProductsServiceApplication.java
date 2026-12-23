package com.seyid.microapp;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Bean;

import com.seyid.microapp.product.Product;
import com.seyid.microapp.product.ProductRepository;

import java.math.BigDecimal;

@SpringBootApplication
@EnableDiscoveryClient
public class ProductsServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(ProductsServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner init(ProductRepository repo){
        return args -> {
            if(repo.count() == 0){
                repo.save(new Product("Laptop", "Informatique", new BigDecimal("1200"), 10));
                repo.save(new Product("Phone", "Téléphonie", new BigDecimal("600"), 25));
            }
        };
    }
}
