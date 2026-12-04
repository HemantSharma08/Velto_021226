package com.solecraft.address.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.solecraft.address.entity.Address;

public interface AddressRepository extends JpaRepository<Address, Long> {

    List<Address> findByUserIdOrderByDefaultAddressDescUpdatedAtDesc(Long userId);

    long countByUserId(Long userId);
}
