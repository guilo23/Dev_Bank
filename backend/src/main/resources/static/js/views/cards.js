import { computed, onMounted, reactive, ref, watch } from '../../vendor/vue.esm-browser.prod.js';
import { requireMoney, useAction } from '../action.js';
import { api } from '../api.js';
import {
  addMonths, currentMonth, formatCard, formatDate, formatMoney, formatMonth, parseMoney,
} from '../format.js';
import { notify } from '../session.js';

export default {
  props: ['account'],
  emits: ['changed'],
  setup(props, { emit }) {
    const cards = ref([]);
    const selectedId = ref(null);
    const month = ref(addMonths(currentMonth(), 1));
    const bill = ref([]);
    const purchase = reactive({ product: '', amount: '', installments: 1 });
    const request = reactive({ type: 'CREDIT', limit: '1.000,00' });
    const loading = useAction();
    const loadingBill = useAction();
    const buying = useAction();
    const paying = useAction();
    const requesting = useAction();

    const card = computed(() => cards.value.find((c) => c.cardId === selectedId.value));
    const isCredit = computed(() => card.value?.cardType === 'CREDIT');
    const outstanding = (i) => (Math.round(i.installmentAmount * 100) - Math.round(i.paidAmount * 100)) / 100;
    const billTotal = computed(
      () => bill.value.reduce((sum, i) => sum + Math.round(outstanding(i) * 100), 0) / 100,
    );

    const loadCards = () =>
      loading.run(async () => {
        cards.value = await api.cards(props.account.accountNumber);
        selectedId.value ??= cards.value[0]?.cardId ?? null;
      });
    const loadBill = () =>
      loadingBill.run(async () => {
        bill.value = isCredit.value ? await api.bill(selectedId.value, month.value) : [];
      });
    async function reload() {
      emit('changed');
      await loadCards();
      await loadBill();
    }

    const buy = () =>
      buying.run(async () => {
        await api.buy(card.value.cardType, {
          cardNumber: card.value.cardNumber,
          productName: purchase.product,
          totalBuying: requireMoney(parseMoney(purchase.amount)),
          installmentNumber: isCredit.value ? purchase.installments : 1,
        });
        Object.assign(purchase, { product: '', amount: '', installments: 1 });
        notify('Compra feita.');
        await reload();
      });
    const payBill = () =>
      paying.run(async () => {
        await api.payBill(selectedId.value, month.value);
        notify('Fatura paga.');
        await reload();
      });
    const payOne = (installment) =>
      paying.run(async () => {
        await api.payCardInstallment(installment.id, outstanding(installment));
        notify('Parcela paga.');
        await reload();
      });
    const requestCard = () =>
      requesting.run(async () => {
        const isCreditRequest = request.type === 'CREDIT';
        const created = await api.requestCard(props.account.accountNumber, {
          cardType: request.type,
          cardLimit: isCreditRequest ? requireMoney(parseMoney(request.limit)) : null,
        });
        selectedId.value = created.cardId;
        notify('Cartão criado.');
        await loadCards();
      });

    const shiftMonth = (count) => (month.value = addMonths(month.value, count));
    watch([selectedId, month], () => {
      paying.error = '';
      loadBill();
    });
    onMounted(loadCards);

    return {
      cards, selectedId, card, isCredit, month, bill, billTotal, purchase, request, loading,
      loadingBill, buying, paying, requesting, buy, payBill, payOne, requestCard, shiftMonth,
      outstanding, formatCard, formatDate, formatMoney, formatMonth,
    };
  },
  template: /* html */ `
    <h1>Cartões</h1>
    <p v-if="loading.error" class="error" role="alert">{{ loading.error }}</p>
    <p v-else-if="!cards.length" class="muted">
      {{ loading.busy ? 'Carregando os cartões…' : 'Esta conta ainda não tem cartão. Peça um abaixo.' }}
    </p>

    <fieldset v-if="cards.length" class="cards">
      <legend class="sr-only">Escolha um cartão</legend>
      <label v-for="c in cards" :key="c.cardId" class="plastic" :class="c.cardType.toLowerCase()">
        <input v-model="selectedId" type="radio" name="card" :value="c.cardId" />
        <span>{{ c.cardType === 'CREDIT' ? 'Crédito' : 'Débito' }}</span>
        <strong>{{ formatCard(c.cardNumber) }}</strong>
        <span v-if="c.cardType === 'CREDIT'">
          {{ formatMoney(c.cardBilling) }} usados de {{ formatMoney(c.cardLimit) }}
          <meter :value="c.cardBilling" :max="c.cardLimit" aria-label="Limite usado"></meter>
        </span>
        <span v-else>Usa o saldo da conta</span>
      </label>
    </fieldset>

    <section v-if="isCredit">
      <div class="heading">
        <h2>Fatura de {{ formatMonth(month) }}</h2>
        <button type="button" class="quiet" @click="shiftMonth(-1)">Mês anterior</button>
        <button type="button" class="quiet" @click="shiftMonth(1)">Próximo mês</button>
      </div>
      <p v-if="loadingBill.error" class="error" role="alert">{{ loadingBill.error }}</p>
      <p v-else-if="!bill.length" class="muted">Nada em aberto neste mês.</p>
      <template v-else>
        <table class="ledger">
          <thead><tr><th>Vence</th><th>Compra</th><th class="num">Em aberto</th><th></th></tr></thead>
          <tbody>
            <tr v-for="i in bill" :key="i.id">
              <td class="date">{{ formatDate(i.dueDate) }}</td>
              <td class="what">{{ i.productName }} ({{ i.installmentNumber }}/{{ i.installmentCount }})</td>
              <td class="num">{{ formatMoney(outstanding(i)) }}</td>
              <td class="num">
                <button type="button" class="quiet" :disabled="paying.busy" @click="payOne(i)">Pagar parcela</button>
              </td>
            </tr>
          </tbody>
        </table>
        <button type="button" :disabled="paying.busy" @click="payBill">Pagar fatura de {{ formatMoney(billTotal) }}</button>
      </template>
      <p v-if="paying.error" class="error" role="alert">{{ paying.error }}</p>
    </section>

    <div class="columns">
      <section v-if="card">
        <h2>Fazer uma compra</h2>
        <form @submit.prevent="buy">
          <label>O que você comprou <input v-model="purchase.product" maxlength="100" required /></label>
          <div class="pair">
            <label>Valor (R$)
              <input v-model="purchase.amount" inputmode="decimal" placeholder="150,00" required />
            </label>
            <label v-if="isCredit">Parcelas
              <input v-model.number="purchase.installments" type="number" min="1" max="24" required />
            </label>
          </div>
          <p v-if="buying.error" class="error" role="alert">{{ buying.error }}</p>
          <button :disabled="buying.busy">Comprar no {{ isCredit ? 'crédito' : 'débito' }}</button>
        </form>
      </section>

      <section>
        <h2>Pedir cartão</h2>
        <form @submit.prevent="requestCard">
          <div class="pair">
            <label>Tipo
              <select v-model="request.type">
                <option value="CREDIT">Crédito</option>
                <option value="DEBIT">Débito</option>
              </select>
            </label>
            <label v-if="request.type === 'CREDIT'">Limite (R$)
              <input v-model="request.limit" inputmode="decimal" required />
            </label>
          </div>
          <p v-if="requesting.error" class="error" role="alert">{{ requesting.error }}</p>
          <button class="secondary" :disabled="requesting.busy">Pedir cartão</button>
        </form>
      </section>
    </div>
  `,
};
