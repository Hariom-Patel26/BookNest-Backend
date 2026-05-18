package com.booknest.order.repository;

import com.booknest.order.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AddressRepository extends JpaRepository<Address, Integer> {
    List<Address> findByCustomerId(int customerId);
    List<Address> findByCity(String city);
    void deleteByCustomerId(int customerId);
}
