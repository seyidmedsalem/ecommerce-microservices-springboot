package com.seyid.microapp;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Bean;

import com.seyid.microapp.customer.Customer;
import com.seyid.microapp.customer.CustomerRepository;

@SpringBootApplication
@EnableDiscoveryClient
public class CustomersServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(CustomersServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner init(CustomerRepository repo){
        return args -> {
            if(repo.count() == 0){
                repo.save(new Customer(null, "Alice", "alice@example.com"));
                repo.save(new Customer(null, "Bob", "bob@example.com"));
            }
        };
    }
}
