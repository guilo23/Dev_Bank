import { onMounted, reactive, ref } from '../../vendor/vue.esm-browser.prod.js';
import { requireMoney, useAction } from '../action.js';
import { api } from '../api.js';
import { formatDate, formatMoney, parseMoney } from '../format.js';
import { notify } from '../session.js';

const STATUS = { TO_PAY: 'A pagar', PARTIAL: 'Paga em parte', PAYED: 'Paga' };
const percent = new Intl.NumberFormat('pt-BR', { style: 'percent', maximumFractionDigits: 2 });

export default {
  props: ['account'],
  emits: ['changed'],
  setup(props, { emit }) {
    const loans = ref([]);
    const openId = ref(null);
    const installments = ref([]);
    const form = reactive({ amount: '', installments: 12, rate: 10, type: 'PERSONAL' });
    const loading = useAction();
    const taking = useAction();
    const paying = useAction();

    const load = () => loading.run(async () => (loans.value = await api.loans()));
    const open = (loanId) =>
      loading.run(async () => {
        paying.error = '';
        installments.value = await api.loanInstallments(loanId);
        openId.value = loanId;
      });
    const take = () =>
      taking.run(async () => {
        const loan = await api.takeLoan({
          accountNumber: props.account.accountNumber,
          loanAmount: requireMoney(parseMoney(form.amount)),
          interestRate: Math.round(form.rate * 100) / 10000,
          installments: form.installments,
          loanType: form.type,
        });
        form.amount = '';
        notify(`${formatMoney(loan.loanAmount)} creditados na sua conta.`);
        emit('changed');
        await load();
        await open(loan.id);
      });
    const outstanding = (i) => (Math.round(i.paymentAmount * 100) - Math.round(i.paidAmount * 100)) / 100;
    const pay = (installment) =>
      paying.run(async () => {
        await api.payLoanInstallment(installment.id, {
          accountNumber: props.account.accountNumber,
          amount: outstanding(installment),
        });
        notify('Parcela paga.');
        emit('changed');
        await open(installment.loanId);
      });

    onMounted(async () => {
      await load();
      if (loans.value.length) await open(loans.value[0].id);
    });
    return {
      loans, openId, installments, form, loading, taking, paying, open, take, pay, outstanding,
      STATUS, percent, formatDate, formatMoney,
    };
  },
  template: /* html */ `
    <h1>Empréstimos</h1>
    <p v-if="loading.error" class="error" role="alert">{{ loading.error }}</p>
    <p v-else-if="!loans.length" class="muted">
      {{ loading.busy ? 'Carregando os empréstimos…' : 'Você não tem empréstimos.' }}
    </p>

    <section v-for="loan in loans" :key="loan.id">
      <div class="heading">
        <h2>{{ formatMoney(loan.loanAmount) }} em {{ loan.installments }}x</h2>
        <button v-if="openId !== loan.id" type="button" class="quiet" @click="open(loan.id)">Ver parcelas</button>
      </div>
      <p class="muted">
        {{ loan.loanType === 'BUSINESS' ? 'Empresarial' : 'Pessoal' }}, contratado em {{ formatDate(loan.startDate) }}.
        Total a pagar: {{ formatMoney(loan.totalPayable) }} (juros de {{ percent.format(loan.interestRate) }} sobre o valor).
      </p>
      <template v-if="openId === loan.id">
        <table class="ledger">
          <thead><tr><th>Vence</th><th>Situação</th><th class="num">Juros</th><th class="num">Parcela</th><th></th></tr></thead>
          <tbody>
            <tr v-for="i in installments" :key="i.id">
              <td class="date">{{ formatDate(i.scheduledPaymentDate) }}</td>
              <td class="what">{{ i.installmentNumber }}ª parcela: {{ STATUS[i.status].toLowerCase() }}</td>
              <td class="num">{{ formatMoney(i.interestAmount) }}</td>
              <td class="num">{{ formatMoney(i.paymentAmount) }}</td>
              <td class="num">
                <button v-if="i.status !== 'PAYED'" type="button" class="quiet" :disabled="paying.busy" @click="pay(i)">
                  Pagar {{ i.status === 'PARTIAL' ? formatMoney(outstanding(i)) : 'parcela' }}
                </button>
              </td>
            </tr>
          </tbody>
        </table>
        <p v-if="paying.error" class="error" role="alert">{{ paying.error }}</p>
      </template>
    </section>

    <section>
      <h2>Contratar empréstimo</h2>
      <form class="narrow" @submit.prevent="take">
        <div class="pair">
          <label>Valor (R$) <input v-model="form.amount" inputmode="decimal" placeholder="1.000,00" required /></label>
          <label>Parcelas <input v-model.number="form.installments" type="number" min="1" max="120" required /></label>
        </div>
        <div class="pair">
          <label>Juros sobre o total (%)
            <input v-model.number="form.rate" type="number" min="0" max="100" step="0.01" required />
          </label>
          <label>Tipo
            <select v-model="form.type">
              <option value="PERSONAL">Pessoal</option>
              <option value="BUSINESS">Empresarial</option>
            </select>
          </label>
        </div>
        <p v-if="taking.error" class="error" role="alert">{{ taking.error }}</p>
        <button :disabled="taking.busy">Contratar e receber na conta</button>
      </form>
    </section>
  `,
};
