import { useCallback, useEffect, useState } from 'react'
import type { FinancialInstrument } from '@/services/instrumentService'
import { walletService, type Wallet } from '@/services/walletService'
import { addQuantities, normalizeQuantity } from '@/utils/quantity'

/** Loads the signed-in user's wallet and exposes the position operations. */
export function useWallet() {
  const [wallet, setWallet] = useState<Wallet | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const reload = useCallback(async () => {
    try {
      const data = await walletService.get()
      setWallet(data)
      setError(null)
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    let ignore = false
    walletService
      .get()
      .then((data) => !ignore && setWallet(data))
      .catch((e: Error) => !ignore && setError(e.message))
      .finally(() => !ignore && setLoading(false))
    return () => {
      ignore = true
    }
  }, [])

  /** Quantity currently held for an instrument, or null when it's not in the wallet. */
  const findPosition = useCallback(
    (instrumentId: string) =>
      wallet?.positions.find((position) => position.financialInstrument.financialInstrumentId === instrumentId) ?? null,
    [wallet],
  )

  /**
   * Adds units of an instrument. The backend allows one position per instrument, so for an
   * instrument already in the wallet the new units are added to the existing quantity.
   */
  const addUnits = useCallback(
    async (instrument: FinancialInstrument, quantity: string) => {
      const existing = findPosition(instrument.financialInstrumentId)
      if (existing) {
        await walletService.updatePosition(existing.positionId, addQuantities(existing.quantity, quantity))
      } else {
        await walletService.addPosition(instrument.financialInstrumentId, normalizeQuantity(quantity))
      }
      await reload()
    },
    [findPosition, reload],
  )

  const setQuantity = useCallback(
    async (positionId: string, quantity: string) => {
      await walletService.updatePosition(positionId, normalizeQuantity(quantity))
      await reload()
    },
    [reload],
  )

  const removePosition = useCallback(
    async (positionId: string) => {
      await walletService.removePosition(positionId)
      await reload()
    },
    [reload],
  )

  return { wallet, loading, error, reload, findPosition, addUnits, setQuantity, removePosition }
}
