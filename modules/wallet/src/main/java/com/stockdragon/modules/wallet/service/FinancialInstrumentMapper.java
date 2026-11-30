package com.stockdragon.modules.wallet.service;

import com.stockdragon.libraries.seaweed.api.FileStorage;
import com.stockdragon.libraries.seaweed.exception.FileStorageException;
import com.stockdragon.libraries.seaweed.model.dto.StoredFile;
import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentDto;
import com.stockdragon.modules.wallet.model.persistence.FinancialInstrument;
import com.stockdragon.modules.wallet.util.LogoFiles;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Component
@RequiredArgsConstructor
public class FinancialInstrumentMapper {

    private static final String WARN_LOGOS_UNAVAILABLE = "Cannot load {} logos, returning instruments without them: {}";

    private final FileStorage fileStorage;

    public List<FinancialInstrumentDto> toDtos(List<FinancialInstrument> instruments) {
        Map<String, byte[]> logos = loadLogos(instruments);
        return instruments.stream()
                .map(instrument -> toDto(instrument, logos))
                .toList();
    }

    public FinancialInstrumentDto toDto(FinancialInstrument instrument) {
        return toDtos(List.of(instrument)).getFirst();
    }

    private FinancialInstrumentDto toDto(FinancialInstrument instrument, Map<String, byte[]> logos) {
        String logoFileId = instrument.getLogoFileId();
        return new FinancialInstrumentDto(
                instrument.getId().toString(),
                instrument.getSymbol(),
                instrument.getName(),
                instrument.getIsin(),
                instrument.getTypeSlug(),
                instrument.getCountrySymbol(),
                instrument.getStockMarket(),
                instrument.getCurrencyCode(),
                logoFileId == null ? null : logos.get(LogoFiles.svgFileId(logoFileId)),
                logoFileId == null ? null : logos.get(LogoFiles.pngFileId(logoFileId))
        );
    }

    private Map<String, byte[]> loadLogos(List<FinancialInstrument> instruments) {
        List<String> fileIds = instruments.stream()
                .map(FinancialInstrument::getLogoFileId)
                .filter(Objects::nonNull)
                .flatMap(id -> Stream.of(LogoFiles.svgFileId(id), LogoFiles.pngFileId(id)))
                .distinct()
                .toList();
        if (fileIds.isEmpty()) {
            return Map.of();
        }
        try {
            return fileStorage.getFiles(fileIds).stream()
                    .collect(Collectors.toMap(StoredFile::id, StoredFile::content));
        } catch (FileStorageException e) {
            log.warn(WARN_LOGOS_UNAVAILABLE, fileIds.size(), e.getMessage());
            return Map.of();
        }
    }
}
