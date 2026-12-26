import { computed, createApp, ref, watch } from '../vendor/vue.esm-browser.prod.js';
import { api } from './api.js';
import { formatMoney } from './format.js';
import { notify, selectAccount, session, setAccounts, signOut } from './session.js';
import AccountView from './views/account.js';
import CardsView from './views/cards.js';
import LoansView from './views/loans.js';
import LoginView from './views/login.js';
import OpenAccountView from './views/open-account.js';
import RegisterView from './views/register.js';
import TransferView from './views/transfer.js';

const publicRoutes = { '/entrar': LoginView, '/cadastro': RegisterView };
const privateRoutes = {
  '/conta': AccountView,
  '/transferir': TransferView,
  '/cartoes': CardsView,
  '/emprestimos': LoansView,
  '/abrir-conta': OpenAccountView,
};
const menu = [
  { path: '/conta', label: 'Extrato' },
  { path: '/transferir', label: 'Transferir' },
  { path: '/cartoes', label: 'Cartões' },
  { path: '/emprestimos', label: 'Empréstimos' },
];

const App = {
  setup() {
    const path = ref(location.hash.slice(1));
    addEventListener('hashchange', () => (path.value = location.hash.slice(1)));

    const loadError = ref('');
    const ready = ref(false);
    const account = computed(() =>
      session.accounts.find((a) => a.accountNumber === session.accountNumber),
    );

    async function refresh() {
      loadError.value = '';
      try {
        setAccounts(await api.accounts(session.customerId));
        ready.value = true;
      } catch (error) {
        loadError.value = error.message;
      }
    }

    watch(
      () => session.token,
      (token) => {
        ready.value = false;
        if (token) refresh();
      },
      { immediate: true },
    );

    const route = computed(() => {
      if (!session.token) return publicRoutes[path.value] ? path.value : '/entrar';
      if (ready.value && !session.accounts.length) return '/abrir-conta';
      return privateRoutes[path.value] ? path.value : '/conta';
    });
    watch(
      route,
      (value) => {
        if (location.hash.slice(1) !== value) location.replace(`#${value}`);
      },
      { immediate: true },
    );

    const view = computed(() => publicRoutes[route.value] ?? privateRoutes[route.value]);

    function leave() {
      signOut();
      notify('Você saiu da conta.');
    }

    return {
      session, menu, route, view, ready, account, loadError, refresh, leave, selectAccount,
      formatMoney,
    };
  },
  template: /* html */ `
    <component v-if="!session.token" :is="view" />
    <div v-else class="shell">
      <header class="topbar">
        <a class="brand" href="#/conta">Dev_Bank</a>
        <nav aria-label="Principal">
          <a v-for="item in menu" :key="item.path" :href="'#' + item.path"
             :aria-current="route === item.path ? 'page' : null">{{ item.label }}</a>
        </nav>
        <div class="who">
          <label v-if="session.accounts.length">
            <span class="sr-only">Conta em uso</span>
            <select :value="session.accountNumber" @change="selectAccount($event.target.value)">
              <option v-for="a in session.accounts" :key="a.accountNumber" :value="a.accountNumber">
                {{ a.accountType === 'SAVINGS' ? 'Poupança' : 'Corrente' }} {{ a.accountNumber }}
              </option>
            </select>
          </label>
          <button type="button" class="quiet" @click="leave">Sair</button>
        </div>
      </header>
      <main>
        <p v-if="loadError" class="error" role="alert">
          {{ loadError }} <button type="button" class="quiet" @click="refresh">Tentar de novo</button>
        </p>
        <p v-else-if="!ready" class="muted">Carregando suas contas…</p>
        <component v-else :is="view" :key="route + session.accountNumber" :account="account"
                   @changed="refresh" />
      </main>
    </div>
    <p class="notice" role="status" :hidden="!session.notice">{{ session.notice }}</p>
  `,
};

createApp(App).mount('#app');
