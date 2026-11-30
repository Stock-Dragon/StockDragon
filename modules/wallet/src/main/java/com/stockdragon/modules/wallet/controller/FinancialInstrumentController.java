package com.stockdragon.modules.wallet.controller;

import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentDto;
import com.stockdragon.modules.wallet.model.dto.PageResponse;
import com.stockdragon.modules.wallet.service.api.FinancialInstrumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/instruments")
@RequiredArgsConstructor
public class FinancialInstrumentController {

    private final FinancialInstrumentService financialInstrumentService;

    @GetMapping
    public PageResponse<FinancialInstrumentDto> getInstruments(@RequestParam(required = false) String query,
                                                               @RequestParam(defaultValue = "0") int page,
                                                               @RequestParam(defaultValue = "20") int size) {
        return financialInstrumentService.getInstruments(query, page, size);
    }

    @GetMapping("/{id}")
    public FinancialInstrumentDto getInstrument(@PathVariable UUID id) {
        return financialInstrumentService.getInstrument(id);
    }
}
