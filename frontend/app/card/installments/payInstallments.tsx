'use client';
import { useState, useEffect } from 'react';
import { mapPaymentToUi } from '@/service/mapper/payment.mapper';
import { PaymentResponseUi } from '@/types/payment';
import { Button } from '@/components/ui/button';
import { payActualBilling, getActualBilling } from '@/service/cardPayment';

export default function PayInstallment() {
  const [installments, setInstallments] =
  useState<PaymentResponseUi[]>([]);
  const [selectedInstallment, setSelectedInstallment] = useState<number | null>(null);
  const [advancePayment, setAdvancePayment] = useState(false);
  const [numToAdvance, setNumToAdvance] = useState(1);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const fetchInstallmentsData = async () => {
      try {
        setLoading(true);
        setError(null);
        const data = await getActualBilling('2025-08');
        const uiData = mapPaymentToUi(data);
        setInstallments(uiData);
        if (data.length > 0) {
          setSelectedInstallment(uiData[0]?.tempId ?? null);
        }
      } catch (err: unknown) {
        if (err instanceof Error) {
          console.error(err.message);
        } else {
          console.error(err);
        }
        setError('Could not load installments.');
      } finally {
        setLoading(false);
      }
    };
    fetchInstallmentsData();
  }, []);

  const handlePayment = async () => {
    if (!selectedInstallment) {
      alert('Please select an installment to pay.');
      return;
    }

    try {
      setLoading(true);
      setError(null);
      await payActualBilling('2025-08');
      alert('Payment successful!');

      setInstallments((prev) => prev.filter((inst) => inst.tempId !== selectedInstallment));
      setSelectedInstallment(null);
      setAdvancePayment(false);
      setNumToAdvance(1);
    } catch (err) {
      console.error(err);
      setError('Error processing payment.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="p-4">
      <h1 className="text-lg font-bold mb-4">Pay Installment / Advance Payments</h1>

      {loading && <p>Loading installments...</p>}
      {error && <p className="text-red-500">{error}</p>}

      {!loading && !error && installments.length > 0 ? (
        <div>
          <label htmlFor="installment-select" className="block text-sm font-medium text-gray-700">
            Select Installment:
          </label>
          <select
            id="installment-select"
            value={selectedInstallment || ''}
            onChange={(e) => setSelectedInstallment(Number(e.target.value))}
            className="mt-1 block w-full pl-3 pr-10 py-2 text-base border-gray-300 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500 sm:text-sm rounded-md"
          >
            {installments.map((inst) => (
              <option key={inst.tempId} value={inst.tempId}>
                {inst.productName} - $ {inst.installmentAmount.toFixed(2)} (Due:{' '}
                {new Date(inst.paymentDate).toLocaleDateString()})
              </option>
            ))}
          </select>

          <div className="mt-4 flex items-center">
            <input
              type="checkbox"
              id="advance-payment"
              checked={advancePayment}
              onChange={(e) => setAdvancePayment(e.target.checked)}
              className="h-4 w-4 text-indigo-600 focus:ring-indigo-500 border-gray-300 rounded"
            />
            <label htmlFor="advance-payment" className="ml-2 block text-sm text-gray-900">
              I want to advance payments
            </label>
          </div>

          {advancePayment && (
            <div className="mt-2">
              <label htmlFor="num-to-advance" className="block text-sm font-medium text-gray-700">
                Number of installments to advance:
              </label>
              <input
                type="number"
                id="num-to-advance"
                min="1"
                value={numToAdvance}
                onChange={(e) => setNumToAdvance(parseInt(e.target.value) || 1)}
                className="mt-1 block w-20 border-gray-300 rounded-md shadow-sm focus:ring-indigo-500 focus:border-indigo-500 sm:text-sm p-2"
              />
            </div>
          )}

          <Button onClick={handlePayment} className="mt-6" disabled={loading}>
            {loading ? 'Processing...' : 'Confirm Payment'}
          </Button>
        </div>
      ) : (
        !loading && !error && <p>No installments found for payment.</p>
      )}
    </div>
  );
}
