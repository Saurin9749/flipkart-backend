package com.flipkart.user.repository;

import com.flipkart.user.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface AddressRepository extends JpaRepository<Address, String> {

    List<Address> findByUserIdAndIsActiveTrue(String userId);

    Optional<Address> findByIdAndUserId(String id, String userId);

    Optional<Address> findByUserIdAndIsDefaultTrue(String userId);

    @Modifying
    @Transactional
    @Query("UPDATE Address a SET a.isDefault = false WHERE a.user.id = :userId")
    void clearDefaultAddress(@Param("userId") String userId);

    long countByUserId(String userId);
}