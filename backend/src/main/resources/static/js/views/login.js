import { reactive } from '../../vendor/vue.esm-browser.prod.js';
import { useAction } from '../action.js';
import { api, ApiError } from '../api.js';
import { signIn } from '../session.js';

export default {
  setup() {
    const form = reactive({ email: '', password: '' });
    const action = useAction();
    const submit = () =>
      action.run(async () => {
        try {
          signIn((await api.login(form.email, form.password)).token);
        } catch (error) {
          if (error.status === 401) throw new ApiError(401, 'E-mail ou senha incorretos.');
          throw error;
        }
      });
    return { form, action, submit };
  },
  template: /* html */ `
    <main class="door">
      <div class="sheet">
        <h1>Dev_Bank</h1>
        <p class="muted">Banco fictício, feito para estudo. Nenhum dinheiro aqui é real.</p>
        <form @submit.prevent="submit">
          <label>E-mail
            <input v-model="form.email" type="email" autocomplete="username" required autofocus />
          </label>
          <label>Senha
            <input v-model="form.password" type="password" autocomplete="current-password" required />
          </label>
          <p v-if="action.error" class="error" role="alert">{{ action.error }}</p>
          <button :disabled="action.busy">{{ action.busy ? 'Entrando…' : 'Entrar' }}</button>
        </form>
        <p>Ainda não é cliente? <a href="#/cadastro">Crie seu cadastro</a></p>
      </div>
    </main>
  `,
};
