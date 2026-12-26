import { reactive } from '../vendor/vue.esm-browser.prod.js';

/** State of something the user triggered: whether it is running and what went wrong. */
export function useAction() {
  const action = reactive({
    busy: false,
    error: '',
    async run(task) {
      if (action.busy) return;
      action.busy = true;
      action.error = '';
      try {
        await task();
      } catch (error) {
        const details = Object.values(error.fields ?? {});
        action.error = details.length ? details.join('. ') : error.message;
      } finally {
        action.busy = false;
      }
    },
  });
  return action;
}

export function requireMoney(value) {
  if (!(value > 0)) throw new Error('Digite um valor maior que zero, como 150,00.');
  return value;
}
