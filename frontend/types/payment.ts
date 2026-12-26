export interface PaymentRequest {
  email: string;
  password: string;
}
export interface PaymentResponse {
  cardNumber: string;
  productName: string;
  installmentNumber: number
  installmentAmount: number;
  paymentDate: Date;
}

export type PaymentResponseUi = PaymentResponse & {
  tempId: number;
};
        // payments.getCard().getCardNumber(),
        // payments.getProductName(),
        // payments.getInstallmentNumber(),
        // payments.getInstallmentAmount(),
        // payments.getDueDate());