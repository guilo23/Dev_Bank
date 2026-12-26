import { reactive } from '../../vendor/vue.esm-browser.prod.js';
import { useAction } from '../action.js';
import { api } from '../api.js';
import { parseMoney } from '../format.js';
import { notify, selectAccount, session } from '../session.js';

export default {
  emits: ['changed'],
  setup(props, { emit }) {
    const form = reactive({ accountType: 'CHECKING', initial: '0,00' });
    const action = useAction();
    const submit = () =>
      action.run(async () => {
        const currentBalance = parseMoney(form.initial);
        if (Number.isNaN(currentBalance)) throw new Error('Digite o depósito como 150,00.');
        const account = await api.openAccount(session.customerId, {
          accountType: form.accountType,
          currentBalance,
        });
        selectAccount(account.accountNumber);
        notify('Conta aberta.');
        location.hash = '#/conta';
        emit('changed');
      });
    return { form, action, submit };
  },
  template: /* html */ `
    <h1>Abrir conta</h1>
    <form class="narrow" @submit.prevent="submit">
      <label>Tipo
        <select v-model="form.accountType">
          <option value="CHECKING">Corrente</option>
          <option value="SAVINGS">Poupança</option>
        </select>
      </label>
      <label>Depósito inicial (R$)
        <input v-model="form.initial" inputmode="decimal" required />
        <small>Dinheiro de mentira. Pode ser zero.</small>
      </label>
      <p v-if="action.error" class="error" role="alert">{{ action.error }}</p>
      <button :disabled="action.busy">Abrir conta</button>
    </form>
  `,
};
