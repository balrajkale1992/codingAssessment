package com.wex.corporatepayments.repository;

import com.wex.corporatepayments.domain.PurchaseTransaction;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseTransactionRepository extends JpaRepository<PurchaseTransaction, UUID> {
}
