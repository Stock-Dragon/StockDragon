package com.stockdragon.modules.wallet.repository;

import com.stockdragon.modules.wallet.model.persistence.FinancialInstrument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface FinancialInstrumentRepository extends JpaRepository<FinancialInstrument, UUID> {
}
