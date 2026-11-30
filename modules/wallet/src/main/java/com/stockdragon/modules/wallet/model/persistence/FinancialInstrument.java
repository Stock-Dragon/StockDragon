package com.stockdragon.modules.wallet.model.persistence;

import com.stockdragon.libraries.jpacommons.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "financial_instrument")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class FinancialInstrument extends BaseEntity {

    @Column(nullable = false, unique = true, length = 32)
    private String symbol;

    @Column(nullable = false)
    private String name;

    @Column(length = 12)
    private String isin;

    @Column(name = "type_slug", nullable = false, length = 32)
    private String typeSlug;

    @Column(name = "country_symbol", length = 8)
    private String countrySymbol;

    @Column(name = "stock_market", length = 64)
    private String stockMarket;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode;

    @Column(name = "logo_file_id")
    private String logoFileId;
}
