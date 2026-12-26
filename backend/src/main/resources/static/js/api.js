import { session, signOut } from './session.js';

export class ApiError extends Error {
  constructor(status, message, fields = {}) {
    super(message);
    this.status = status;
    this.fields = fields;
  }
}

async function request(method, path, body) {
  const headers = {};
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (session.token) headers.Authorization = `Bearer ${session.token}`;

  let response;
  try {
    response = await fetch(path, { method, headers, body: JSON.stringify(body) });
  } catch {
    throw new ApiError(0, 'Sem conexão com o servidor. Verifique a rede e tente de novo.');
  }
  const text = await response.text();
  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    // Not every error has a JSON body.
  }
  if (response.ok) return data;
  if (response.status === 401 && session.token) {
    signOut();
    throw new ApiError(401, 'Sua sessão expirou. Entre de novo.');
  }
  throw new ApiError(response.status, data?.detail ?? 'Não foi possível concluir.', data?.fields);
}

const get = (path) => request('GET', path);
const post = (path, body) => request('POST', path, body);
const id = encodeURIComponent;

export const api = {
  login: (email, password) => post('/auth/login', { email, password }),
  register: (customer) => post('/auth/register', customer),

  accounts: (customerId) => get(`/bia/account/list/${id(customerId)}`),
  account: (account) => get(`/bia/account/${id(account)}`),
  openAccount: (customerId, body) => post(`/bia/account/${id(customerId)}`, body),
  deposit: (account, amount) => post(`/bia/account/balanceIn/${id(account)}`, { amount }),
  withdraw: (account, amount) => post(`/bia/account/balanceOut/${id(account)}`, { amount }),
  statement: (account, page, size) =>
    get(`/bia/transactions/page?accountNumber=${id(account)}&page=${page}&size=${size}`),
  transfer: (account, body) => post(`/bia/transactions/${id(account)}`, body),

  cards: (account) => get(`/bia/cards/list/${id(account)}`),
  requestCard: (account, body) => post(`/bia/cards/add/${id(account)}`, body),
  buy: (type, body) => post(`/bia/cards/${type === 'CREDIT' ? 'credit' : 'debit'}`, body),
  bill: (cardId, month) => get(`/bia/payments/billing/${id(cardId)}?month=${id(month)}`),
  payBill: (cardId, month) => post(`/bia/cards/credit/${id(cardId)}`, { month }),
  payCardInstallment: (installmentId, amount) =>
    post(`/bia/payments/card/${id(installmentId)}`, { amount }),

  loans: () => get('/bia/loans'),
  takeLoan: (body) => post('/bia/loans', body),
  loanInstallments: (loanId) => get(`/bia/loans/${id(loanId)}/payments`),
  payLoanInstallment: (installmentId, body) =>
    post(`/bia/payments/loan/${id(installmentId)}`, body),
};
