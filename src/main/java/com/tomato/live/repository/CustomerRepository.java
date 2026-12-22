
package com.tomato.live.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tomato.live.entity.Customer;

public interface CustomerRepository
        extends JpaRepository<Customer, UUID> {

    Optional<Customer> findByPhone(String phone);
}
