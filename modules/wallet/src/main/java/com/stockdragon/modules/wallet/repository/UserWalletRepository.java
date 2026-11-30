package com.stockdragon.modules.wallet.repository;

import com.stockdragon.modules.wallet.model.persistence.UserWallet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserWalletRepository extends JpaRepository<UserWallet, UUID> {

    @Query("""
        SELECT DISTINCT w FROM UserWallet w
        LEFT JOIN FETCH w.positions p
        LEFT JOIN FETCH p.financialInstrument
        WHERE w.user.id = :userId
    """)
    Optional<UserWallet> findWithPositionsByUserId(@Param("userId") UUID userId);

    Optional<UserWallet> findByUserId(UUID userId);

    @Modifying
    @Query(nativeQuery = true, value = """
        INSERT INTO user_wallet (id, created_at, updated_at, user_id)
        VALUES (gen_random_uuid(), LOCALTIMESTAMP, LOCALTIMESTAMP, :userId)
        ON CONFLICT (user_id) DO NOTHING
    """)
    void createIfMissing(@Param("userId") UUID userId);
}
