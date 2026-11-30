package com.stockdragon.modules.wallet.model.dto;

import java.time.LocalDateTime;
import java.util.List;

public record WalletDto(
        String walletId,
        String userId,
        LocalDateTime updatedAt,
        List<PositionDto> positions
) {}
