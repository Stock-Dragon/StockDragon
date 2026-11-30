package com.stockdragon.modules.task.handler.impl;

import com.stockdragon.libraries.instrumentsprovider.api.InstrumentsFetchingService;
import com.stockdragon.libraries.instrumentsprovider.model.dto.FetchedInstrument;
import com.stockdragon.libraries.seaweed.api.FileStorage;
import com.stockdragon.libraries.seaweed.model.dto.StoredFile;
import com.stockdragon.modules.task.handler.TaskContext;
import com.stockdragon.modules.task.handler.TaskHandler;
import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentData;
import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentSyncResult;
import com.stockdragon.modules.wallet.service.api.FinancialInstrumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class InstrumentsSyncTaskHandler implements TaskHandler {

    static final int BATCH_SIZE = 100;

    private static final String KEY = "xtb-instruments-sync";
    private static final String NAME = "XTB instruments synchronization";
    private static final String DESCRIPTION =
            "Fetches instruments from XTB, stores their logos and updates the financial instruments catalogue.";

    private static final String SVG_EXTENSION = ".svg";
    private static final String PNG_EXTENSION = ".png";

    private static final String LOG_FETCHING = "Fetching instruments from XTB";
    private static final String LOG_FETCHED = "Fetched %d instruments, skipped %d with missing symbol, name, type or currency";
    private static final String LOG_CANCELLED = "Cancelled after synchronizing %d of %d instruments";
    private static final String LOG_FINISHED = "Created %d and updated %d instruments, stored %d logos";

    private final InstrumentsFetchingService instrumentsFetchingService;
    private final FileStorage fileStorage;
    private final FinancialInstrumentService financialInstrumentService;

    @Override
    public String getKey() {
        return KEY;
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public String getDescription() {
        return DESCRIPTION;
    }

    @Override
    public void execute(TaskContext context) {
        context.log(LOG_FETCHING);
        List<FetchedInstrument> fetched = instrumentsFetchingService.fetchAllInstruments();
        List<FetchedInstrument> instruments = fetched.stream().filter(this::isComplete).toList();
        context.log(LOG_FETCHED.formatted(fetched.size(), fetched.size() - instruments.size()));
        context.reportProgress(0, instruments.size());

        FinancialInstrumentSyncResult result = FinancialInstrumentSyncResult.empty();
        int logos = 0;
        for (int from = 0; from < instruments.size(); from += BATCH_SIZE) {
            if (context.isCancellationRequested()) {
                context.log(LOG_CANCELLED.formatted(from, instruments.size()));
                return;
            }
            List<FetchedInstrument> batch = instruments.subList(from, Math.min(from + BATCH_SIZE, instruments.size()));
            logos += storeLogos(batch);
            result = result.plus(financialInstrumentService.upsertAll(batch.stream().map(this::toData).toList()));
            context.reportProgress(from + batch.size(), instruments.size());
        }
        context.log(LOG_FINISHED.formatted(result.created(), result.updated(), logos));
    }

    private int storeLogos(List<FetchedInstrument> batch) {
        List<StoredFile> files = new ArrayList<>();
        for (FetchedInstrument instrument : batch) {
            if (instrument.logoSvg() != null) {
                files.add(StoredFile.svg(instrument.symbol() + SVG_EXTENSION, instrument.logoSvg()));
            }
            if (instrument.logoPng() != null) {
                files.add(StoredFile.png(instrument.symbol() + PNG_EXTENSION, instrument.logoPng()));
            }
        }
        if (!files.isEmpty()) {
            fileStorage.uploadFiles(files);
        }
        return (int) batch.stream().filter(this::hasLogo).count();
    }

    private FinancialInstrumentData toData(FetchedInstrument instrument) {
        return new FinancialInstrumentData(
                instrument.symbol(),
                displayName(instrument),
                instrument.isin(),
                instrument.typeSlug(),
                instrument.instrumentCountrySymbol(),
                instrument.stockMarket(),
                instrument.currencyCode(),
                hasLogo(instrument) ? instrument.symbol() : null
        );
    }

    private String displayName(FetchedInstrument instrument) {
        return isBlank(instrument.companyName()) ? instrument.name() : instrument.companyName();
    }

    private boolean hasLogo(FetchedInstrument instrument) {
        return instrument.logoSvg() != null || instrument.logoPng() != null;
    }

    private boolean isComplete(FetchedInstrument instrument) {
        return !isBlank(instrument.symbol())
                && !isBlank(displayName(instrument))
                && !isBlank(instrument.typeSlug())
                && !isBlank(instrument.currencyCode());
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
