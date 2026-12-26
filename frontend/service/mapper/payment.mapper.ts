import { PaymentResponse, PaymentResponseUi } from '@/types/payment';

export const mapPaymentToUi = (
  data: PaymentResponse[]
): PaymentResponseUi[] =>
  data.map((item, index) => ({
    ...item,
    tempId: index + 1,
  }));