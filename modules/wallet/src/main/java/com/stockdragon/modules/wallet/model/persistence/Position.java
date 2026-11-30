package com.stockdragon.modules.wallet.model.persistence;

import com.stockdragon.libraries.jpacommons.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(
        name = "position",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_wallet_id", "financial_instrument_id"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Position extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_wallet_id", nullable = false)
    private UserWallet userWallet;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "financial_instrument_id", nullable = false)
    private FinancialInstrument financialInstrument;

    @Column(nullable = false, precision = 19, scale = 6)
    private BigDecimal quantity;
}
