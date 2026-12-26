import { computed, onMounted, ref } from '../../vendor/vue.esm-browser.prod.js';
import { requireMoney, useAction } from '../action.js';
import { api } from '../api.js';
import { formatDate, formatMoney, parseMoney, withRunningBalance } from '../format.js';
import { notify } from '../session.js';

const PAGE_SIZE = 20;

function describe(line) {
  if (line.type !== 'TRANSFER') return line.description;
  return line.isIncoming
    ? `Transferência de ${line.senderName}`
    : `Transferência para ${line.receiverName}`;
}

export default {
  props: ['account'],
  setup(props) {
    const number = props.account.accountNumber;
    const balance = ref(props.account.currentBalance);
    const lines = ref([]);
    const hasMore = ref(false);
    const loading = useAction();
    const moving = useAction();
    const amount = ref('');
    let page = 0;

    const reload = () =>
      loading.run(async () => {
        const [account, result] = await Promise.all([
          api.account(number),
          api.statement(number, 0, PAGE_SIZE),
        ]);
        page = 0;
        balance.value = account.currentBalance;
        lines.value = result.content;
        hasMore.value = result.page.totalPages > 1;
      });

    const loadMore = () =>
      loading.run(async () => {
        const result = await api.statement(number, page + 1, PAGE_SIZE);
        page += 1;
        lines.value.push(...result.content);
        hasMore.value = page + 1 < result.page.totalPages;
      });

    const move = (kind) =>
      moving.run(async () => {
        await api[kind](number, requireMoney(parseMoney(amount.value)));
        amount.value = '';
        notify(kind === 'deposit' ? 'Depósito feito.' : 'Saque feito.');
        await reload();
      });

    onMounted(reload);
    const rows = computed(() => withRunningBalance(lines.value, number, balance.value));
    return {
      balance, rows, hasMore, loading, moving, amount, loadMore, move, describe, formatDate,
      formatMoney,
    };
  },
  template: /* html */ `
    <div class="balance">
      <h1>{{ formatMoney(balance) }}</h1>
      <p class="muted">
        Saldo da conta {{ account.accountNumber }}, de {{ account.customerName }}.
        <a href="#/abrir-conta">Abrir outra conta</a>
      </p>
    </div>

    <form class="inline" @submit.prevent="move('deposit')">
      <label>Valor (R$)
        <input v-model="amount" inputmode="decimal" placeholder="150,00" required />
      </label>
      <button :disabled="moving.busy">Depositar</button>
      <button type="button" class="secondary" :disabled="moving.busy" @click="move('withdraw')">Sacar</button>
      <p v-if="moving.error" class="error" role="alert">{{ moving.error }}</p>
    </form>

    <p v-if="loading.error" class="error" role="alert">{{ loading.error }}</p>
    <p v-else-if="!rows.length" class="muted">
      {{ loading.busy ? 'Carregando o extrato…' : 'Nenhuma movimentação ainda. Faça um depósito para começar.' }}
    </p>
    <table v-if="rows.length" class="ledger">
      <caption class="sr-only">Extrato, do mais recente para o mais antigo</caption>
      <thead>
        <tr><th>Data</th><th>Lançamento</th><th class="num">Entrou</th><th class="num">Saiu</th><th class="num">Saldo</th></tr>
      </thead>
      <tbody>
        <tr v-for="line in rows" :key="line.id">
          <td class="date">{{ formatDate(line.transactionDate) }}</td>
          <td class="what">{{ describe(line) }}</td>
          <td class="num in">{{ line.isIncoming ? formatMoney(line.amount) : '' }}</td>
          <td class="num out">{{ line.isIncoming ? '' : formatMoney(line.amount) }}</td>
          <td class="num after">{{ formatMoney(line.balance) }}</td>
        </tr>
      </tbody>
    </table>
    <button v-if="hasMore" type="button" class="secondary" :disabled="loading.busy" @click="loadMore">
      Mostrar lançamentos anteriores
    </button>
  `,
};
