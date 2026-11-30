package com.stockdragon.modules.wallet.repository;

import com.stockdragon.modules.wallet.model.persistence.FinancialInstrument;
import com.stockdragon.modules.wallet.model.persistence.Position;
import com.stockdragon.modules.wallet.model.persistence.UserWallet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PositionRepository extends JpaRepository<Position, UUID> {

    boolean existsByUserWalletAndFinancialInstrument(UserWallet userWallet, FinancialInstrument financialInstrument);

    @Query("""
        SELECT p FROM Position p
        JOIN FETCH p.financialInstrument
        WHERE p.id = :positionId AND p.userWallet.user.id = :userId
    """)
    Optional<Position> findByIdAndUserId(@Param("positionId") UUID positionId, @Param("userId") UUID userId);
}
