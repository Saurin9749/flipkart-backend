package com.flipkart.inventory.repository;

import com.flipkart.inventory.entity.Inventory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryRepository extends JpaRepository<Inventory, String> {

    Optional<Inventory> findByProductId(String productId);

    Page<Inventory> findBySellerId(String sellerId, Pageable pageable);

    @Query("SELECT i FROM Inventory i WHERE (i.totalQuantity - i.reservedQuantity) <= i.reorderLevel")
    List<Inventory> findLowStockItems();

    @Modifying
    @Transactional
    @Query("UPDATE Inventory i SET i.reservedQuantity = i.reservedQuantity + :qty " +
           "WHERE i.productId = :productId AND (i.totalQuantity - i.reservedQuantity) >= :qty")
    int reserveStock(@Param("productId") String productId, @Param("qty") int qty);

    @Modifying
    @Transactional
    @Query("UPDATE Inventory i SET " +
           "i.reservedQuantity = i.reservedQuantity - :qty, " +
           "i.totalQuantity = i.totalQuantity - :qty, " +
           "i.soldQuantity = i.soldQuantity + :qty " +
           "WHERE i.productId = :productId")
    void confirmSale(@Param("productId") String productId, @Param("qty") int qty);

    @Modifying
    @Transactional
    @Query("UPDATE Inventory i SET i.reservedQuantity = i.reservedQuantity - :qty " +
           "WHERE i.productId = :productId AND i.reservedQuantity >= :qty")
    void releaseReservation(@Param("productId") String productId, @Param("qty") int qty);
}
