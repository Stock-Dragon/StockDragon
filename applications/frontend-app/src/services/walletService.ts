import { request } from '@/services/httpClient'
import type { FinancialInstrument } from '@/services/instrumentService'

/** Mirrors the backend `PositionDto`. */
export interface Position {
  positionId: string
  financialInstrument: FinancialInstrument
  /** BigDecimal on the backend (max 13 integer + 6 fraction digits). */
  quantity: number
}

/** Mirrors the backend `WalletDto`. */
export interface Wallet {
  walletId: string
  userId: string
  updatedAt: string
  positions: Position[]
}

// Quantities are sent as strings so no precision is lost before they reach BigDecimal.
export const walletService = {
  get: () => request<Wallet>('/wallet'),
  addPosition: (financialInstrumentId: string, quantity: string) =>
    request<Position>('/wallet/positions', { method: 'POST', body: { financialInstrumentId, quantity } }),
  updatePosition: (positionId: string, quantity: string) =>
    request<Position>(`/wallet/positions/${encodeURIComponent(positionId)}`, { method: 'PATCH', body: { quantity } }),
  removePosition: (positionId: string) =>
    request<void>(`/wallet/positions/${encodeURIComponent(positionId)}`, { method: 'DELETE' }),
}
