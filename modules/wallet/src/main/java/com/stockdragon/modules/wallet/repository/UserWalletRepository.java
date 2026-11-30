package com.stockdragon.modules.wallet.repository;

import com.stockdragon.modules.wallet.model.persistence.UserWallet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface UserWalletRepository extends JpaRepository<UserWallet, UUID> {
}
