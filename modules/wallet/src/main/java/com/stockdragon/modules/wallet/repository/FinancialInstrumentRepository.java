package com.stockdragon.modules.wallet.repository;

import com.stockdragon.modules.wallet.model.persistence.FinancialInstrument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface FinancialInstrumentRepository extends JpaRepository<FinancialInstrument, UUID> {

    List<FinancialInstrument> findAllBySymbolIn(Collection<String> symbols);

    @Query("""
        SELECT i FROM FinancialInstrument i
        WHERE LOWER(i.symbol) LIKE :pattern ESCAPE '\\'
            OR LOWER(i.name) LIKE :pattern ESCAPE '\\'
            OR LOWER(i.isin) LIKE :pattern ESCAPE '\\'
    """)
    Page<FinancialInstrument> search(@Param("pattern") String pattern, Pageable pageable);
}
