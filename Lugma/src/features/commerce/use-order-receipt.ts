import { useMutation, useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { ApiError } from '@/shared/api/errors';
import {
  downloadOrderReceiptPdf,
  ensureOrderReceipt,
  loadOrderReceipt,
  receiptIsEligible,
  type CustomerReceipt,
} from './receipt';
import {
  openReceiptPdf,
  receiptStorageAccessRequired,
} from './open-receipt';

export function useOrderReceipt(orderId?: string, status?: string) {
  const [storagePromptOpen, setStoragePromptOpen] = useState(false);
  const eligible = receiptIsEligible(status);
  const existing = useQuery({
    queryKey: ['mobile', 'customer', 'receipt', orderId],
    queryFn: () => loadOrderReceipt(orderId as string),
    enabled: Boolean(orderId) && eligible,
    retry: false,
  });
  const mutation = useMutation<CustomerReceipt, Error, boolean>({
    mutationFn: async (storageAccessApproved = false) => {
      if (!orderId) throw new ApiError('VALIDATION', 'Order is required');
      const receipt = await ensureOrderReceipt(orderId);
      const pdf = await downloadOrderReceiptPdf(orderId);
      await openReceiptPdf(orderId, pdf, storageAccessApproved);
      return receipt;
    },
    retry: false,
  });
  return {
    eligible,
    pending: mutation.isPending,
    saved: mutation.isSuccess,
    error: mutation.error,
    receipt: (mutation.data ?? existing.data) as CustomerReceipt | undefined,
    storagePromptOpen,
    open: async () => {
      if (!orderId || mutation.isPending || !eligible) return;
      if (await receiptStorageAccessRequired()) {
        setStoragePromptOpen(true);
        return;
      }
      mutation.mutate(false);
    },
    cancelStoragePrompt: () => setStoragePromptOpen(false),
    confirmStoragePrompt: () => {
      setStoragePromptOpen(false);
      mutation.mutate(true);
    },
    retry: () => mutation.mutate(false),
  };
}
