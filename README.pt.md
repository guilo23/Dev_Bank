# Dev_Bank

[![CI](https://github.com/guilo23/Dev_Bank/actions/workflows/ci.yaml/badge.svg)](https://github.com/guilo23/Dev_Bank/actions/workflows/ci.yaml)

[Read in English](README.md)

Banco simulado com contas, transferências, cartões e empréstimos. API em Java 21 e Spring Boot, interface em Vue 3 e dados no PostgreSQL.

![Extrato da conta, com entradas, saídas e o saldo depois de cada lançamento](docs/conta.png)

## Por que existe

É um projeto de estudo. Um banco parece um CRUD, mas obriga a resolver problemas que um CRUD esconde: dois saques ao mesmo tempo, uma transferência que falha no meio, R$ 100 em 3 parcelas, um cliente tentando ver a conta de outro. Nenhum dinheiro ou dado aqui é real.

## O que dá para fazer

- Criar cadastro, entrar e abrir contas corrente ou poupança
- Depositar, sacar e transferir, com extrato paginado
- Pedir cartão de crédito ou débito, comprar em até 24 parcelas e pagar a parcela ou a fatura do mês
- Contratar empréstimo, que cai na conta, e pagar as parcelas

![Cartões, com a fatura do mês em aberto](docs/cartoes.png)

## Como rodar

Você precisa de Git e Docker com Compose.

```bash
git clone https://github.com/guilo23/Dev_Bank
cd Dev_Bank
docker compose up --build
```

Quando aparecer `Started DevBankApplication`, abra <http://localhost:8080> e entre com um dos clientes fictícios. A senha de todos é `demo1234`.

| E-mail | O que tem |
| --- | --- |
| `ana@devbank.demo` | Duas contas, cartões, fatura em aberto e empréstimo |
| `bruno@devbank.demo` | Uma conta |
| `carla@devbank.demo` | Uma conta |

A documentação da API fica em <http://localhost:8080/swagger-ui.html>. Se a porta 8080 estiver ocupada, use `APP_PORT=8081 docker compose up --build`. As outras opções estão em [`.env.example`](.env.example). Para apagar o banco e recomeçar, rode `docker compose down --volumes`.

### Sem Docker

Com o JDK 21 instalado, o perfil padrão usa um banco H2 em memória, com os mesmos clientes:

```bash
cd backend
./mvnw spring-boot:run
```

### Testes

```bash
cd backend
./mvnw verify                      # formatação, PMD e testes do backend
node --test "src/test/js/*.test.js"  # funções da interface, com Node 22 ou mais novo
./mvnw spotless:apply              # corrige a formatação
```

## Arquitetura

```mermaid
flowchart LR
    B[Navegador<br/>Vue 3] -->|JSON e token JWT| C[Controllers]
    subgraph Spring Boot
        C -->|"@PreAuthorize"| P[AccessPolicy]
        C --> S[Services]
        S -->|toda mudança de saldo| L[LedgerService]
    end
    S --> D[(PostgreSQL)]
    L -->|trava a conta e grava| D
```

O código do backend fica em `backend/src/main/java/com/bia/dev_bank`, separado por camada. A interface fica em `backend/src/main/resources/static`, e o esquema do banco em `backend/src/main/resources/db/migration`.

## Decisões técnicas

**Só um lugar move dinheiro.** Todo débito e crédito passa por [`LedgerService`](backend/src/main/java/com/bia/dev_bank/service/LedgerService.java), que trava a conta, altera o saldo e grava a transação juntos. O saldo de uma conta é sempre a soma do seu extrato, e os testes conferem isso.

**Trava pessimista, sempre na mesma ordem.** A conta é lida com `SELECT ... FOR UPDATE`, então dois saques simultâneos não gastam o mesmo saldo. Transferências travam as contas em ordem de número, para que duas em sentidos opostos não fiquem esperando uma pela outra. O custo é que operações na mesma conta entram em fila.

**Permissão declarada em cada rota.** Cada endpoint diz com `@PreAuthorize` de quem é o recurso. Um teste percorre todas as rotas protegidas e falha se alguma não tiver regra. Um recurso inexistente responde 403, igual ao de outra pessoa, para não revelar o que existe.

**Centavos não somem.** Valores usam `BigDecimal`. Quando a divisão não é exata, as primeiras parcelas levam os centavos que sobram: R$ 100 em 3 vira 33,34 + 33,33 + 33,33.

**Interface sem build.** O Vue entra como módulo do navegador, guardado no repositório, e o Spring Boot serve os arquivos. Não há Node, bundler nem CORS para configurar. Em troca, não há TypeScript nem componentes `.vue`, e a política de segurança de conteúdo precisa de `unsafe-eval`, porque o Vue compila os templates no navegador.

**Flyway cuida do esquema.** As mesmas migrações rodam no PostgreSQL e no H2 dos testes, e o Hibernate só valida. Os dados de demonstração ficam em uma pasta separada.

## Limitações

- O token fica no `sessionStorage`, dura 1 hora e não pode ser revogado antes disso.
- Não há limite de tentativas de login, confirmação de e-mail nem recuperação de senha.
- Os testes automáticos de concorrência usam H2, que não é idêntico ao PostgreSQL.
- Qualquer pessoa pode depositar, escolher o limite do cartão e aprovar o próprio empréstimo. Não há análise de crédito.
- Os juros do empréstimo são uma taxa única sobre o total, sem amortização. Não há multa por atraso.
- O CPF é conferido só no formato, sem os dígitos verificadores.
- As telas não têm testes automáticos, só as funções de formatação e cálculo.

## Próximos passos

- Rodar os testes de integração em um PostgreSQL real, com Testcontainers
- Limitar tentativas de login
- Aceitar uma chave de idempotência nas transferências, para que repetir o envio não transfira duas vezes
- Testar os fluxos principais da interface no navegador

## Autores

[Guilherme Alves de Amorim](https://github.com/guilo23) e [Reinan Vieira](https://github.com/reinanmat)

O Vue (MIT) e a fonte Archivo (OFL 1.1) estão em `backend/src/main/resources/static/vendor`, com suas licenças.

## Licença

[MIT](LICENSE)
