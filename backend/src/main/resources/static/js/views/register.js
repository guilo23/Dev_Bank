import { reactive } from '../../vendor/vue.esm-browser.prod.js';
import { useAction } from '../action.js';
import { api, ApiError } from '../api.js';
import { signIn } from '../session.js';

const digits = (text) => text.replace(/\D/g, '');

export default {
  setup() {
    const form = reactive({ name: '', email: '', cpf: '', birthday: '', phone: '', password: '' });
    const action = useAction();

    const maskCpf = () => {
      form.cpf = digits(form.cpf)
        .slice(0, 11)
        .replace(/(\d{3})(\d)/, '$1.$2')
        .replace(/(\d{3})\.(\d{3})(\d)/, '$1.$2.$3')
        .replace(/(\d{3})(\d{1,2})$/, (all, a, b) => (form.cpf.length > 11 ? `${a}-${b}` : all));
    };

    const submit = () =>
      action.run(async () => {
        try {
          await api.register({
            name: form.name,
            email: form.email,
            CPF: form.cpf,
            birthday: form.birthday,
            phoneNumber: digits(form.phone),
            password: form.password,
          });
        } catch (error) {
          if (error.status === 409) {
            throw new ApiError(409, 'Já existe um cadastro com esse e-mail ou CPF.');
          }
          throw error;
        }
        signIn((await api.login(form.email, form.password)).token);
      });
    return { form, action, submit, maskCpf };
  },
  template: /* html */ `
    <main class="door">
      <div class="sheet">
        <h1>Crie seu cadastro</h1>
        <p class="muted">Use dados inventados: este é um projeto de estudo.</p>
        <form @submit.prevent="submit">
          <label>Nome <input v-model="form.name" autocomplete="name" required /></label>
          <label>E-mail <input v-model="form.email" type="email" autocomplete="email" required /></label>
          <div class="pair">
            <label>CPF
              <input v-model="form.cpf" inputmode="numeric" placeholder="000.000.000-00"
                     pattern="\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2}" title="000.000.000-00"
                     @input="maskCpf" required />
            </label>
            <label>Nascimento <input v-model="form.birthday" type="date" required /></label>
          </div>
          <label>Celular com DDD
            <input v-model="form.phone" type="tel" autocomplete="tel" placeholder="11 90000-0000" required />
          </label>
          <label>Senha
            <input v-model="form.password" type="password" minlength="6" autocomplete="new-password" required />
            <small>Pelo menos 6 caracteres</small>
          </label>
          <p v-if="action.error" class="error" role="alert">{{ action.error }}</p>
          <button :disabled="action.busy">{{ action.busy ? 'Criando…' : 'Criar cadastro' }}</button>
        </form>
        <p>Já é cliente? <a href="#/entrar">Entre</a></p>
      </div>
    </main>
  `,
};
