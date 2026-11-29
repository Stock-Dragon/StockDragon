package com.stockdragon.libraries.instrumentsprovider.service;

import com.stockdragon.libraries.instrumentsprovider.api.InstrumentsFetchingService;
import com.stockdragon.libraries.instrumentsprovider.config.XtbProperties;
import com.stockdragon.libraries.instrumentsprovider.model.dto.FetchedInstrument;
import com.stockdragon.libraries.instrumentsprovider.model.dto.FetchedLogos;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.function.Function;
import java.util.function.Supplier;

@Slf4j
@Service
@RequiredArgsConstructor
public class InstrumentsProviderService implements InstrumentsFetchingService {

    private static final String INFO_FETCHING = "Fetching details of {} XTB instruments";
    private static final String INFO_FETCHED = "Fetched {} XTB instruments: {} with ISIN, {} with logo";
    private static final String WARN_STEP_FAILED = "Cannot fetch {} for {}: {}";
    private static final String STEP_ISIN = "ISIN";
    private static final String STEP_LOGO = "logo";

    private final XtbInstrumentListService xtbInstrumentListService;
    private final IsinFetchingService isinFetchingService;
    private final LogoFetchingService logoFetchingService;
    private final XtbProperties xtbProperties;
    private final ExecutorService instrumentsProviderExecutor;

    @Override
    public List<FetchedInstrument> fetchAllInstruments() {
        List<FetchedInstrument> instruments = xtbInstrumentListService.fetchInstruments();
        log.info(INFO_FETCHING, instruments.size());
        List<CompletableFuture<FetchedInstrument>> futures = instruments.stream()
                .map(instrument -> CompletableFuture.supplyAsync(() -> withDetails(instrument), instrumentsProviderExecutor))
                .toList();
        try {
            List<FetchedInstrument> result = futures.stream().map(CompletableFuture::join).toList();
            log.info(INFO_FETCHED, result.size(), count(result, FetchedInstrument::isin),
                    count(result, FetchedInstrument::logoSvg));
            return result;
        } catch (CompletionException e) {
            throw e.getCause() instanceof RuntimeException cause ? cause : e;
        }
    }

    private FetchedInstrument withDetails(FetchedInstrument instrument) {
        String symbol = instrument.symbol();
        Optional<String> isin = xtbProperties.fetchIsins()
                ? attempt(STEP_ISIN, symbol, () -> isinFetchingService.getIsin(instrument.instrumentByBranchSlug()))
                : Optional.empty();
        Optional<FetchedLogos> logos = attempt(STEP_LOGO, symbol, () -> logoFetchingService.getLogos(symbol));
        return instrument
                .withIsin(isin.orElse(null))
                .withLogoSvg(logos.map(FetchedLogos::logoSvg).orElse(null))
                .withLogoPng(logos.map(FetchedLogos::logoPng).orElse(null));
    }

    private <T> Optional<T> attempt(String step, String symbol, Supplier<Optional<T>> action) {
        try {
            return action.get();
        } catch (RuntimeException e) {
            log.warn(WARN_STEP_FAILED, step, symbol, e.getMessage());
            return Optional.empty();
        }
    }

    private long count(List<FetchedInstrument> instruments, Function<FetchedInstrument, ?> field) {
        return instruments.stream().map(field).filter(Objects::nonNull).count();
    }
}
