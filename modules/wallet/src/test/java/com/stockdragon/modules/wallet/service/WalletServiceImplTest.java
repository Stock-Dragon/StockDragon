package com.stockdragon.modules.wallet.service;

import com.stockdragon.modules.wallet.exception.FinancialInstrumentNotFoundException;
import com.stockdragon.modules.wallet.exception.PositionAlreadyExistsException;
import com.stockdragon.modules.wallet.exception.PositionNotFoundException;
import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentDto;
import com.stockdragon.modules.wallet.model.dto.WalletDto;
import com.stockdragon.modules.wallet.model.persistence.FinancialInstrument;
import com.stockdragon.modules.wallet.model.persistence.Position;
import com.stockdragon.modules.wallet.model.persistence.UserWallet;
import com.stockdragon.modules.wallet.model.request.AddPositionRequest;
import com.stockdragon.modules.wallet.model.request.UpdatePositionRequest;
import com.stockdragon.modules.wallet.repository.FinancialInstrumentRepository;
import com.stockdragon.modules.wallet.repository.PositionRepository;
import com.stockdragon.modules.wallet.repository.UserWalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WalletServiceImplTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    private UserWalletRepository userWalletRepository;
    @Mock
    private PositionRepository positionRepository;
    @Mock
    private FinancialInstrumentRepository financialInstrumentRepository;
    @Mock
    private FinancialInstrumentMapper financialInstrumentMapper;

    private WalletServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new WalletServiceImpl(userWalletRepository, positionRepository,
                financialInstrumentRepository, financialInstrumentMapper);
    }

    @Test
    void createsWalletOnFirstRead() {
        UserWallet wallet = withId(new UserWallet());
        touch(wallet, LocalDateTime.now());
        when(userWalletRepository.findWithPositionsByUserId(USER_ID))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(wallet));
        when(financialInstrumentMapper.toDtos(List.of())).thenReturn(List.of());

        WalletDto dto = service.getWallet(USER_ID);

        var order = inOrder(userWalletRepository);
        order.verify(userWalletRepository).findWithPositionsByUserId(USER_ID);
        order.verify(userWalletRepository).createIfMissing(USER_ID);
        order.verify(userWalletRepository).findWithPositionsByUserId(USER_ID);
        assertThat(dto.walletId()).isEqualTo(wallet.getId().toString());
        assertThat(dto.userId()).isEqualTo(USER_ID.toString());
        assertThat(dto.positions()).isEmpty();
    }

    @Test
    void returnsPositionsSortedBySymbolWithLatestUpdate() {
        UserWallet wallet = withId(new UserWallet());
        LocalDateTime walletUpdate = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime positionUpdate = walletUpdate.plusDays(1);
        touch(wallet, walletUpdate);
        Position msft = position(wallet, instrument("MSFT.US"), positionUpdate);
        Position aapl = position(wallet, instrument("AAPL.US"), walletUpdate);
        wallet.getPositions().addAll(List.of(msft, aapl));
        when(userWalletRepository.findWithPositionsByUserId(USER_ID)).thenReturn(Optional.of(wallet));
        when(financialInstrumentMapper.toDtos(List.of(aapl.getFinancialInstrument(), msft.getFinancialInstrument())))
                .thenReturn(List.of(dto("AAPL.US"), dto("MSFT.US")));

        WalletDto result = service.getWallet(USER_ID);

        assertThat(result.positions()).extracting(p -> p.financialInstrument().symbol())
                .containsExactly("AAPL.US", "MSFT.US");
        assertThat(result.positions().getFirst().positionId()).isEqualTo(aapl.getId().toString());
        assertThat(result.updatedAt()).isEqualTo(positionUpdate);
        verify(userWalletRepository, never()).createIfMissing(any());
    }

    @Test
    void addPositionRejectsUnknownInstrument() {
        UUID instrumentId = UUID.randomUUID();
        when(financialInstrumentRepository.findById(instrumentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addPosition(USER_ID, new AddPositionRequest(instrumentId, BigDecimal.ONE)))
                .isInstanceOf(FinancialInstrumentNotFoundException.class);
    }

    @Test
    void addPositionRejectsInstrumentAlreadyInWallet() {
        FinancialInstrument instrument = instrument("AAPL.US");
        UserWallet wallet = withId(new UserWallet());
        when(financialInstrumentRepository.findById(instrument.getId())).thenReturn(Optional.of(instrument));
        when(userWalletRepository.findByUserId(USER_ID)).thenReturn(Optional.of(wallet));
        when(positionRepository.existsByUserWalletAndFinancialInstrument(wallet, instrument)).thenReturn(true);

        assertThatThrownBy(() -> service.addPosition(USER_ID, new AddPositionRequest(instrument.getId(), BigDecimal.ONE)))
                .isInstanceOf(PositionAlreadyExistsException.class);
        verify(positionRepository, never()).saveAndFlush(any());
    }

    @Test
    void addPositionTranslatesConcurrentDuplicate() {
        FinancialInstrument instrument = instrument("AAPL.US");
        UserWallet wallet = withId(new UserWallet());
        when(financialInstrumentRepository.findById(instrument.getId())).thenReturn(Optional.of(instrument));
        when(userWalletRepository.findByUserId(USER_ID)).thenReturn(Optional.of(wallet));
        when(positionRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> service.addPosition(USER_ID, new AddPositionRequest(instrument.getId(), BigDecimal.ONE)))
                .isInstanceOf(PositionAlreadyExistsException.class);
    }

    @Test
    void addPositionStoresQuantity() {
        FinancialInstrument instrument = instrument("AAPL.US");
        UserWallet wallet = withId(new UserWallet());
        when(financialInstrumentRepository.findById(instrument.getId())).thenReturn(Optional.of(instrument));
        when(userWalletRepository.findByUserId(USER_ID)).thenReturn(Optional.of(wallet));
        when(positionRepository.saveAndFlush(any())).thenAnswer(invocation -> withId(invocation.getArgument(0)));
        when(financialInstrumentMapper.toDto(instrument)).thenReturn(dto("AAPL.US"));

        var result = service.addPosition(USER_ID, new AddPositionRequest(instrument.getId(), new BigDecimal("2.5")));

        assertThat(result.quantity()).isEqualByComparingTo("2.5");
        assertThat(result.financialInstrument().symbol()).isEqualTo("AAPL.US");
    }

    @Test
    void updatePositionRejectsPositionOfAnotherUser() {
        UUID positionId = UUID.randomUUID();
        when(positionRepository.findByIdAndUserId(positionId, USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updatePosition(USER_ID, positionId, new UpdatePositionRequest(BigDecimal.TEN)))
                .isInstanceOf(PositionNotFoundException.class);
    }

    @Test
    void updatePositionChangesQuantity() {
        Position position = position(withId(new UserWallet()), instrument("AAPL.US"), LocalDateTime.now());
        when(positionRepository.findByIdAndUserId(position.getId(), USER_ID)).thenReturn(Optional.of(position));
        when(financialInstrumentMapper.toDto(position.getFinancialInstrument())).thenReturn(dto("AAPL.US"));

        var result = service.updatePosition(USER_ID, position.getId(), new UpdatePositionRequest(BigDecimal.TEN));

        assertThat(position.getQuantity()).isEqualByComparingTo(BigDecimal.TEN);
        assertThat(result.quantity()).isEqualByComparingTo(BigDecimal.TEN);
    }

    @Test
    void removePositionDeletesOwnedPosition() {
        Position position = position(withId(new UserWallet()), instrument("AAPL.US"), LocalDateTime.now());
        when(positionRepository.findByIdAndUserId(position.getId(), USER_ID)).thenReturn(Optional.of(position));

        service.removePosition(USER_ID, position.getId());

        verify(positionRepository).delete(position);
    }

    @Test
    void removePositionRejectsUnknownPosition() {
        UUID positionId = UUID.randomUUID();
        when(positionRepository.findByIdAndUserId(positionId, USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.removePosition(USER_ID, positionId))
                .isInstanceOf(PositionNotFoundException.class);
        verify(positionRepository, never()).delete(any());
    }

    private FinancialInstrument instrument(String symbol) {
        return withId(new FinancialInstrument(symbol, symbol, null, "cashstocks", "US", "NASDAQ", "USD", null));
    }

    private Position position(UserWallet wallet, FinancialInstrument instrument, LocalDateTime updatedAt) {
        Position position = withId(new Position(wallet, instrument, BigDecimal.ONE));
        touch(position, updatedAt);
        return position;
    }

    private FinancialInstrumentDto dto(String symbol) {
        return new FinancialInstrumentDto(UUID.randomUUID().toString(), symbol, symbol, null,
                "cashstocks", "US", "NASDAQ", "USD", null, null);
    }

    private static <T> T withId(T entity) {
        ReflectionTestUtils.setField(entity, "id", UUID.randomUUID());
        return entity;
    }

    private static void touch(Object entity, LocalDateTime updatedAt) {
        ReflectionTestUtils.setField(entity, "updatedAt", updatedAt);
    }
}
