import { reactive } from '../vendor/vue.esm-browser.prod.js';

const KEY = 'devbank.session';

/** sessionStorage: survives a reload, but not closing the tab. */
export const session = reactive({
  token: null,
  customerId: null,
  accounts: [],
  accountNumber: null,
  notice: '',
  ...JSON.parse(sessionStorage.getItem(KEY) ?? '{}'),
});

function save() {
  const { token, customerId, accountNumber } = session;
  sessionStorage.setItem(KEY, JSON.stringify({ token, customerId, accountNumber }));
}

/** The token is only decoded to know who signed in. The server is the one that verifies it. */
export function signIn(token) {
  const payload = token.split('.')[1].replaceAll('-', '+').replaceAll('_', '/');
  session.token = token;
  session.customerId = JSON.parse(atob(payload)).customerId;
  save();
}

export function signOut() {
  Object.assign(session, { token: null, customerId: null, accounts: [], accountNumber: null });
  sessionStorage.removeItem(KEY);
}

export function setAccounts(accounts) {
  session.accounts = accounts;
  if (!accounts.some((a) => a.accountNumber === session.accountNumber)) {
    session.accountNumber = accounts[0]?.accountNumber ?? null;
  }
  save();
}

export function selectAccount(accountNumber) {
  session.accountNumber = accountNumber;
  save();
}

let timer;
export function notify(message) {
  clearTimeout(timer);
  session.notice = message;
  timer = setTimeout(() => (session.notice = ''), 5000);
}
