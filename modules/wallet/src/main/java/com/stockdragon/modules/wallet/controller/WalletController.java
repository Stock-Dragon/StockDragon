package com.stockdragon.modules.wallet.controller;

import com.stockdragon.modules.auth.security.UserPrincipal;
import com.stockdragon.modules.wallet.model.dto.PositionDto;
import com.stockdragon.modules.wallet.model.dto.WalletDto;
import com.stockdragon.modules.wallet.model.request.AddPositionRequest;
import com.stockdragon.modules.wallet.model.request.UpdatePositionRequest;
import com.stockdragon.modules.wallet.service.api.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/wallet")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;

    @GetMapping
    public WalletDto getWallet(@AuthenticationPrincipal UserPrincipal principal) {
        return walletService.getWallet(principal.getUserId());
    }

    @PostMapping("/positions")
    @ResponseStatus(HttpStatus.CREATED)
    public PositionDto addPosition(@AuthenticationPrincipal UserPrincipal principal,
                                   @Valid @RequestBody AddPositionRequest request) {
        return walletService.addPosition(principal.getUserId(), request);
    }

    @PatchMapping("/positions/{positionId}")
    public PositionDto updatePosition(@AuthenticationPrincipal UserPrincipal principal,
                                      @PathVariable UUID positionId,
                                      @Valid @RequestBody UpdatePositionRequest request) {
        return walletService.updatePosition(principal.getUserId(), positionId, request);
    }

    @DeleteMapping("/positions/{positionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removePosition(@AuthenticationPrincipal UserPrincipal principal,
                               @PathVariable UUID positionId) {
        walletService.removePosition(principal.getUserId(), positionId);
    }
}
