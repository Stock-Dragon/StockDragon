package com.stockdragon.modules.wallet.service.api;

import com.stockdragon.modules.wallet.model.dto.PositionDto;
import com.stockdragon.modules.wallet.model.dto.WalletDto;
import com.stockdragon.modules.wallet.model.request.AddPositionRequest;
import com.stockdragon.modules.wallet.model.request.UpdatePositionRequest;

import java.util.UUID;

public interface WalletService {

    WalletDto getWallet(UUID userId);

    PositionDto addPosition(UUID userId, AddPositionRequest request);

    PositionDto updatePosition(UUID userId, UUID positionId, UpdatePositionRequest request);

    void removePosition(UUID userId, UUID positionId);
}
