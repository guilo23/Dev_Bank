import { reactive } from '../../vendor/vue.esm-browser.prod.js';
import { requireMoney, useAction } from '../action.js';
import { api } from '../api.js';
import { formatMoney, parseMoney } from '../format.js';
import { notify } from '../session.js';

export default {
  props: ['account'],
  emits: ['changed'],
  setup(props, { emit }) {
    const form = reactive({ destiny: '', amount: '' });
    const action = useAction();
    const submit = () =>
      action.run(async () => {
        const done = await api.transfer(props.account.accountNumber, {
          amount: requireMoney(parseMoney(form.amount)),
          destinyAccountNumber: form.destiny.trim(),
        });
        notify(`${formatMoney(done.amount)} transferidos para ${done.receiverName}.`);
        emit('changed');
        location.hash = '#/conta';
      });
    return { form, action, submit, formatMoney };
  },
  template: /* html */ `
    <h1>Transferir</h1>
    <p class="muted">Saldo disponível: {{ formatMoney(account.currentBalance) }}</p>
    <form class="narrow" @submit.prevent="submit">
      <label>Conta de destino
        <input v-model="form.destiny" placeholder="00000000-0" required />
      </label>
      <label>Valor (R$)
        <input v-model="form.amount" inputmode="decimal" placeholder="150,00" required />
      </label>
      <p v-if="action.error" class="error" role="alert">{{ action.error }}</p>
      <button :disabled="action.busy">{{ action.busy ? 'Transferindo…' : 'Transferir' }}</button>
    </form>
  `,
};
