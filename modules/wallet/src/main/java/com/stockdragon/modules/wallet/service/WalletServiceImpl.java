package com.stockdragon.modules.wallet.service;

import com.stockdragon.modules.wallet.exception.FinancialInstrumentNotFoundException;
import com.stockdragon.modules.wallet.exception.PositionAlreadyExistsException;
import com.stockdragon.modules.wallet.exception.PositionNotFoundException;
import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentDto;
import com.stockdragon.modules.wallet.model.dto.PositionDto;
import com.stockdragon.modules.wallet.model.dto.WalletDto;
import com.stockdragon.modules.wallet.model.persistence.FinancialInstrument;
import com.stockdragon.modules.wallet.model.persistence.Position;
import com.stockdragon.modules.wallet.model.persistence.UserWallet;
import com.stockdragon.modules.wallet.model.request.AddPositionRequest;
import com.stockdragon.modules.wallet.model.request.UpdatePositionRequest;
import com.stockdragon.modules.wallet.repository.FinancialInstrumentRepository;
import com.stockdragon.modules.wallet.repository.PositionRepository;
import com.stockdragon.modules.wallet.repository.UserWalletRepository;
import com.stockdragon.modules.wallet.service.api.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class WalletServiceImpl implements WalletService {

    private static final Comparator<Position> BY_SYMBOL =
            Comparator.comparing(position -> position.getFinancialInstrument().getSymbol());

    private final UserWalletRepository userWalletRepository;
    private final PositionRepository positionRepository;
    private final FinancialInstrumentRepository financialInstrumentRepository;
    private final FinancialInstrumentMapper financialInstrumentMapper;

    @Override
    @Transactional
    public WalletDto getWallet(UUID userId) {
        UserWallet wallet = findOrCreate(userId, userWalletRepository::findWithPositionsByUserId);
        List<Position> positions = wallet.getPositions().stream().sorted(BY_SYMBOL).toList();
        List<FinancialInstrumentDto> instruments = financialInstrumentMapper.toDtos(
                positions.stream().map(Position::getFinancialInstrument).toList());
        List<PositionDto> positionDtos = IntStream.range(0, positions.size())
                .mapToObj(i -> toDto(positions.get(i), instruments.get(i)))
                .toList();
        return new WalletDto(wallet.getId().toString(), userId.toString(), lastUpdate(wallet), positionDtos);
    }

    @Override
    @Transactional
    public PositionDto addPosition(UUID userId, AddPositionRequest request) {
        UUID instrumentId = request.financialInstrumentId();
        FinancialInstrument instrument = financialInstrumentRepository.findById(instrumentId)
                .orElseThrow(() -> new FinancialInstrumentNotFoundException(instrumentId));
        UserWallet wallet = findOrCreate(userId, userWalletRepository::findByUserId);
        if (positionRepository.existsByUserWalletAndFinancialInstrument(wallet, instrument)) {
            throw new PositionAlreadyExistsException(instrumentId);
        }
        try {
            Position position = positionRepository.saveAndFlush(new Position(wallet, instrument, request.quantity()));
            return toDto(position, financialInstrumentMapper.toDto(instrument));
        } catch (DataIntegrityViolationException e) {
            throw new PositionAlreadyExistsException(instrumentId);
        }
    }

    @Override
    @Transactional
    public PositionDto updatePosition(UUID userId, UUID positionId, UpdatePositionRequest request) {
        Position position = loadPosition(userId, positionId);
        position.setQuantity(request.quantity());
        positionRepository.flush();
        return toDto(position, financialInstrumentMapper.toDto(position.getFinancialInstrument()));
    }

    @Override
    @Transactional
    public void removePosition(UUID userId, UUID positionId) {
        positionRepository.delete(loadPosition(userId, positionId));
    }

    private UserWallet findOrCreate(UUID userId, Function<UUID, Optional<UserWallet>> finder) {
        return finder.apply(userId).orElseGet(() -> {
            userWalletRepository.createIfMissing(userId);
            return finder.apply(userId).orElseThrow();
        });
    }

    private Position loadPosition(UUID userId, UUID positionId) {
        return positionRepository.findByIdAndUserId(positionId, userId)
                .orElseThrow(() -> new PositionNotFoundException(positionId));
    }

    private PositionDto toDto(Position position, FinancialInstrumentDto instrument) {
        return new PositionDto(position.getId().toString(), instrument, position.getQuantity());
    }

    private LocalDateTime lastUpdate(UserWallet wallet) {
        return Stream.concat(Stream.of(wallet.getUpdatedAt()), wallet.getPositions().stream().map(Position::getUpdatedAt))
                .max(Comparator.naturalOrder())
                .orElseThrow();
    }
}
