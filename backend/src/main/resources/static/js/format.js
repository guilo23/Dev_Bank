const money = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

export const formatMoney = (value) => money.format(value);

/** "2026-01-31" -> "31/01/2026", without going through Date and its time zones. */
export const formatDate = (iso) => iso.split('-').reverse().join('/');

export const formatCard = (number) => number.replace(/(.{4})(?=.)/g, '$1 ');

/**
 * Reads an amount as typed in Brazil: "1.234,56", "1234,56" or "1234.56".
 * Returns NaN when it is not a valid amount with up to two decimals.
 */
export function parseMoney(text) {
  const clean = String(text).replace(/R\$|\s/g, '');
  if (/^(\d+|\d{1,3}(\.\d{3})+)(,\d{1,2})?$/.test(clean)) {
    return Number(clean.replaceAll('.', '').replace(',', '.'));
  }
  return /^\d+\.\d{1,2}$/.test(clean) ? Number(clean) : NaN;
}

/** "2026-01" shifted by a number of months. */
export function addMonths(yearMonth, count) {
  const [year, month] = yearMonth.split('-').map(Number);
  const total = year * 12 + (month - 1) + count;
  return `${Math.floor(total / 12)}-${String((total % 12) + 1).padStart(2, '0')}`;
}

export function currentMonth(now = new Date()) {
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
}

export function formatMonth(yearMonth) {
  const [year, month] = yearMonth.split('-').map(Number);
  return new Intl.DateTimeFormat('pt-BR', { month: 'long', year: 'numeric' }).format(
    new Date(year, month - 1, 1),
  );
}

/**
 * Adds to each statement line (newest first) its direction and the balance right after it,
 * walking back from the balance the account had after the first line.
 */
export function withRunningBalance(lines, accountNumber, latestBalance) {
  let cents = Math.round(latestBalance * 100);
  return lines.map((line) => {
    const isIncoming = line.destinyAccountNumber === accountNumber;
    const balance = cents / 100;
    cents += (isIncoming ? -1 : 1) * Math.round(line.amount * 100);
    return { ...line, isIncoming, balance, balanceBefore: cents / 100 };
  });
}
