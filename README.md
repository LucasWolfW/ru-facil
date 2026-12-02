# RU Fácil

App para digitalizar o ciclo de refeição do Restaurante Universitário: consultar o cardápio, comprar créditos via Pix, reservar a refeição, entrar com QR Code na catraca e acompanhar previsão × realizado na gestão.

Projeto da disciplina Arquitetura de Software (AS27S) — UTFPR Dois Vizinhos.
Aluno: Lucas Giovane Wolf Wiebbelling (trabalho individual).

- **Quadro do projeto:** https://github.com/users/LucasWolfW/projects/1 (épicos, histórias e tarefas)
- **Documentação:** regras de negócio, requisitos e diagramas C4/sequência nos PDFs das Semanas 1 a 3 e na Entrega Final.

## Funcionalidades do MVP

| # | Funcionalidade | Regras | Back-end | Front-end |
|---|---|---|---|---|
| 1 | **Contas**: cadastro, login e perfil com preço | RN01–RN03 | `contas/` | Login, Início |
| 2 | **Cardápio**: semana atual e próxima; gestor publica | RN12, RN14 | `cardapio/` | Cardápio, Gestão |
| 3 | **Carteira**: recarga Pix (cobrança + webhook), saldo e extrato | RN04, RN05 | `carteira/` | Carteira |
| 4 | **Reservas**: horário-limite, uma por refeição, capacidade, valor bloqueado, cancelamento e penalidade por faltas | RN06–RN09 | `reservas/` | Cardápio, Início |
| 5 | **QR Code e catraca**: QR dinâmico de 30 s assinado (HMAC), uso único, débito na passagem | RN10, RN11 | `acesso/` | Meu QR, Catraca |
| + | **Painel de gestão**: previsão (reservas) × realizado (passagens) | RN15 | `admin/` | Gestão |

## Arquitetura

Monólito modular em camadas, como no diagrama C4 da Semana 3:

```
web/  (React + Vite, PWA)  ──REST/JSON──▶  api/  (Spring Boot 4, Java 21)  ──JPA──▶  PostgreSQL
                                             módulos: contas · cardapio · carteira · reservas · acesso · admin
```

- Cada módulo tem entidade, repositório, serviço (regras) e controlador (HTTP).
- Saldo e valores sempre em **centavos (long)**; toda mudança de saldo gera linha no extrato **na mesma transação**.
- O fluxo de reserva segue o diagrama de sequência: valida horário-limite, duplicidade, capacidade e penalidade → bloqueia o valor → grava a reserva.
- Autenticação sem sessão: token assinado com HMAC-SHA256 no cabeçalho `Authorization: Bearer`.
- Perfis: usuário comum e gestor (`ADMIN`), que acessa `/admin/**` e a catraca (`/acesso/validar`).

### Decisões do MVP (diferenças em relação ao desenho final)

| No desenho | No MVP | Por quê |
|---|---|---|
| Login pelo SSO da UTFPR | E-mail e senha | O SSO exige credenciais institucionais; a autenticação fica isolada em `contas/`, que é a porta para trocar depois. |
| PSP Pix real | Cobrança simulada + webhook `POST /pix/webhook` (com segredo) e botão "Simular pagamento" | Não há conta em PSP; o fluxo (saldo só entra após a confirmação) é o mesmo. |
| Redis para impedir reuso do QR | Coluna `nonce` única na tabela de passagens | Mesmo efeito, uma dependência a menos. |
| RabbitMQ + worker | Não incluído | Nenhuma das 5 funcionalidades precisa de processamento assíncrono ainda. |
| App Android da catraca | Tela "Catraca" do gestor no front-end | Leitores de QR USB "digitam" o código no campo; o app nativo fica para depois. |

## Como rodar

Pré-requisitos: Java 21, Node 20+ e PostgreSQL (ou Docker).

```bash
# 1. Banco
docker compose up -d                      # ou crie o banco "rufacil" (usuário/senha rufacil) no seu PostgreSQL

# 2. API (http://localhost:8080)
cd api
./mvnw spring-boot:run

# 3. Front-end (http://localhost:5173)
cd web
npm install
npm run dev
```

Na primeira execução a API cria as tabelas e carrega dados de demonstração: o cardápio desta semana e da próxima e o gestor **admin@rufacil.dev / admin123** (troque com a variável `ADMIN_SENHA`). Contas de usuário são criadas pela tela de cadastro.

Variáveis de ambiente da API: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `RUFACIL_SEGREDO`, `PIX_WEBHOOK_SEGREDO`, `CORS_ORIGENS`, `ADMIN_SENHA`, `PORT`.

### Roteiro de demonstração

1. Cadastre-se como estudante → Início mostra saldo R$ 0,00 e o cardápio de hoje.
2. Carteira → Gerar Pix → **Simular pagamento** → saldo e extrato atualizam.
3. Cardápio → Reservar (prato principal ou vegetariano) → valor fica bloqueado; tente reservar de novo (recusado) e cancele (valor volta).
4. Meu QR → QR renova a cada 30 s → **Copiar código**.
5. Entre como gestor → Catraca → cole o código → **LIBERADO** com débito; o mesmo código de novo → "já foi usado".
6. Gestão → previsão × realizado da semana e publicação de cardápio.

## Testes

```bash
cd api
./mvnw test
```

`RegrasDeReservaTest` usa banco H2 em memória e um relógio fixo para testar as regras: bloqueio do valor por perfil, horário-limite, uma reserva por refeição, capacidade, cancelamento com devolução, saldo insuficiente, penalidade de 3 faltas e gratuidade do bolsista.

## Endpoints principais

| Método | Caminho | Descrição |
|---|---|---|
| POST | `/auth/cadastro`, `/auth/login` | Conta e token |
| GET | `/me` | Usuário, saldo e preço |
| GET | `/cardapio?data=AAAA-MM-DD` | Cardápio da semana |
| POST | `/carteira/recargas` · GET `/carteira/extrato` | Recarga Pix e extrato |
| POST | `/pix/webhook` | Confirmação do PSP (cabeçalho `X-Webhook-Secret`) |
| GET/POST/DELETE | `/reservas` | Listar, reservar, cancelar |
| GET | `/acesso/qr` | QR dinâmico do usuário |
| POST | `/acesso/validar` | Catraca (gestor) |
| GET | `/admin/painel` · POST `/admin/cardapio` | Gestão |
