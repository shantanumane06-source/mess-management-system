package com.smartmess.repository;

import com.smartmess.entity.Customer;
import com.smartmess.entity.enums.CustomerStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByCustomerCode(String customerCode);

    Optional<Customer> findByFullMobile(String fullMobile);

    boolean existsByFullMobile(String fullMobile);

    boolean existsByFullMobileAndIdNot(String fullMobile, Long id);

    List<Customer> findByStatusOrderByFullNameAsc(CustomerStatus status);

    List<Customer> findAllByOrderByIdDesc();

    long countByStatus(CustomerStatus status);

    @Query("SELECT COALESCE(SUM(c.advanceBalance), 0) FROM Customer c")
    BigDecimal sumTotalAdvanceBalance();

    @Query("SELECT COALESCE(MAX(c.id), 0) FROM Customer c")
    Long findMaxId();

    @Query("SELECT c FROM Customer c WHERE " +
           "(:status IS NULL OR c.status = :status) AND " +
           "(:query IS NULL OR :query = '' OR " +
           "LOWER(c.customerCode) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(c.fullName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "c.mobileNumber LIKE CONCAT('%', :query, '%') OR " +
           "c.fullMobile LIKE CONCAT('%', :query, '%')) " +
           "ORDER BY c.id DESC")
    List<Customer> searchCustomers(@Param("query") String query, @Param("status") CustomerStatus status);
}
