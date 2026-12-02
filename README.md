# Nexo Gestão

**Da venda no caixa à visão do negócio, em um só sistema.**

O Nexo Gestão reúne PDV, catálogo, estoque, equipe e indicadores para ajudar pequenos negócios a acompanhar a operação. O administrador organiza a empresa e analisa os resultados; os colaboradores registram vendas em uma interface que também oferece modo totem.

Este é um projeto de portfólio com instalação própria, desenvolvido com **Java 21, Spring Boot, React e PostgreSQL**. Não há instância pública ativa: a antiga hospedagem no Railway foi descontinuada. Quem instalar o projeto utiliza seu próprio banco, sua hospedagem e suas contas de integração.

![Dashboard do Nexo Gestão com dados fictícios de demonstração](docs/images/dashboard.png)

*Interface real do projeto, com dados fictícios de demonstração.*

[Instalar](#instalação-com-docker) · [Entender as integrações](docs/INTEGRACOES.md) · [Publicar em seu servidor](docs/PUBLICACAO.md)

## O que você pode fazer

| Na operação | No Nexo Gestão |
| --- | --- |
| Vender e acompanhar a disponibilidade | Caixa com carrinho, registro da forma de pagamento e baixa de estoque validada no servidor |
| Organizar o catálogo | Produtos, categorias, preços, custos opcionais, promoções e fotos opcionais |
| Trabalhar com diferentes controles | Estoque convencional, cotas por intervalo e validade comercial |
| Entender os resultados | Faturamento, comparação semanal de receitas e custos, curva ABC e ranking por quantidade |
| Acompanhar períodos e compromissos | Relatórios em PDF, filtros por período e calendário |
| Dividir responsabilidades | Perfis ADMIN e COLABORADOR, com permissões verificadas pela API |
| Separar negócios | Dados vinculados à empresa do usuário autenticado |
| Consultar a operação rapidamente | Atalhos de estoque, vendas, promoções, alertas e outros dados, sem depender de IA |

O pagamento no caixa é **registrado manualmente**: a seleção de Pix ou cartão não cria uma cobrança nem comprova recebimento. Os comprovantes e relatórios em PDF não substituem documentos fiscais. A IA, quando configurada, orienta e analisa; ela não executa alterações no negócio.

## Como o sistema funciona

1. Cadastre a empresa e o primeiro administrador na tela inicial.
2. Entre com o CNPJ da empresa, CPF e senha do usuário.
3. Organize categorias, produtos, preços e estoque. Adicione custos para enriquecer as análises de margem.
4. Cadastre sua equipe e registre vendas pelo Caixa. O backend valida preços, quantidades e disponibilidade.
5. Acompanhe os resultados no Dashboard, em Tendências, nos relatórios e nas consultas do Agente.
6. Ative os serviços externos que fizerem sentido para sua instalação.

```mermaid
flowchart LR
    Pessoa[Administrador ou colaborador] --> Web[React / Vite]
    Web --> API[API Java / Spring Boot]
    API --> Banco[(PostgreSQL)]
    API -. opcional .-> IA[Provedor de IA]
    Telegram[Bot Telegram opcional] --> API
    API -. extensão .-> Pagamento[Gateway de pagamento]
    API -. extensão .-> Canal[WhatsApp ou outro canal]
```

## O que está pronto e o que você precisa conectar

As três integrações começam **desligadas**. Nenhum bot, chave de IA ou gateway de uma instalação anterior é ativado pelos valores padrão.

| Recurso | Entregue no repositório | Para utilizar |
| --- | --- | --- |
| Operação principal | Vendas, estoque, equipe, calendário e relatórios | Configurar PostgreSQL e segredo JWT |
| Agente de IA | Contrato `ProvedorIa` e adaptador Gemini | Selecionar `AI_PROVIDER=gemini`, informar sua chave e um modelo disponível na sua conta; outro provedor exige adaptador |
| Telegram | Adaptador com login por empresa e permissões | Criar seu bot e informar provedor, token e nome do bot |
| WhatsApp/outro canal | Contrato `CanalComunicacao` | Implementar o adaptador, autenticação das mensagens e recepção de webhooks |
| Pagamento online | Contrato `GatewayPagamento`, tipos de cobrança/evento e implementação desativada | Implementar o gateway e o fluxo de pedidos, confirmação, idempotência e conciliação |
| Fotos de produtos | Upload assinado para Cloudinary | Informar as credenciais da sua conta; sem elas, use o catálogo sem upload |

Os pontos de extensão ficam em [`sistema-gestao/src/main/java/com/nexo/sistema_gestao/integration`](sistema-gestao/src/main/java/com/nexo/sistema_gestao/integration). O [guia de integrações](docs/INTEGRACOES.md) explica arquivos, variáveis, ativação e o trabalho necessário para cada API. Mudar apenas o nome de um provedor não implementado não habilita a funcionalidade.

## Instalação com Docker

Você precisa de Git e Docker com Compose v2 em execução. Os containers incluem Java, Node, Nginx e PostgreSQL; não é necessário instalar essas ferramentas separadamente.

```sh
git clone https://github.com/Pehzinz/Sistema-de-Gerenciamento.git
cd Sistema-de-Gerenciamento
```

Copie `.env.example` da **raiz** para `.env`:

```powershell
# PowerShell
Copy-Item .env.example .env
```

```sh
# Linux/macOS
cp .env.example .env
```

Preencha `POSTGRES_PASSWORD` e `JWT_SECRET` no novo arquivo. Gere **dois valores aleatórios diferentes**, um para cada segredo. Para gerar um valor no PowerShell:

```powershell
$bytes = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
[Convert]::ToBase64String($bytes)
```

No Linux/macOS, você pode usar `openssl rand -hex 32`. O JWT exige pelo menos 32 bytes. Mantenha `AI_PROVIDER`, `PAYMENT_PROVIDER` e `COMMUNICATION_PROVIDER` como `none` para começar sem APIs externas.

```sh
docker compose config --quiet
docker compose up -d --build --wait
```

Abra **http://localhost:8088** e clique em **Cadastre sua Empresa aqui**. O primeiro build baixa imagens e dependências. O backend cria as tabelas em um banco novo com `DB_DDL_AUTO=update`; nenhum usuário ou senha padrão é criado.

| Serviço | Acesso padrão |
| --- | --- |
| Interface | `http://localhost:8088` |
| Verificação da API pelo proxy | `http://localhost:8088/api/health` |
| PostgreSQL local | `localhost:5432`, banco e usuário `nexo`, senha do seu `.env` |
| API entre containers | `http://api:8080` |

O Nginx encaminha `/api` ao backend e atende rotas internas do React. O banco persiste no volume `postgres_data`. As portas publicadas estão limitadas ao computador local; para acesso externo, configure domínio, HTTPS e proxy conforme o [guia de publicação](docs/PUBLICACAO.md).

```sh
docker compose ps
docker compose logs --tail=100 api
docker compose down
```

`down` preserva o volume do banco. Alterações no `.env` exigem recriar os serviços com `docker compose up -d`. A senha inicial do PostgreSQL só é aplicada na criação de um volume novo; alterar o arquivo não troca a senha de um banco existente.

## Desenvolvimento sem containers

Pré-requisitos: **JDK 21**, **Node.js 24 com npm** e **PostgreSQL** (o Compose usa a versão 17). Crie um banco vazio e um usuário com acesso a ele.

No backend:

```powershell
cd sistema-gestao
Copy-Item .env.example .env
# Edite DB_URL, DB_USER, DB_PASSWORD e JWT_SECRET antes de iniciar.
.\mvnw.cmd spring-boot:run
```

A partir de `sistema-gestao`, o Spring importa o `.env` local como propriedades; use `CHAVE=valor`, sem aspas. Variáveis de ambiente têm prioridade. Em Linux/macOS, use `bash mvnw spring-boot:run` e `cp` para copiar o exemplo.

Em outro terminal, a partir da raiz:

```powershell
cd nexo-gestao-front
Copy-Item .env.example .env.local
npm ci
npm run dev
```

Abra **http://localhost:5173**. A API local usa a porta **8080**. `VITE_API_URL` define o endereço público da API durante o build do frontend; variáveis `VITE_` são públicas e nunca devem conter segredos. Em produção, sem essa variável, o frontend utiliza `/api` na mesma origem.

## Banco e hospedagem próprios

Você pode usar o Compose em um servidor com Docker ou hospedar a API, o frontend e o PostgreSQL separadamente. Configure `DB_URL` no formato JDBC, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `CORS_ALLOWED_ORIGINS` e a URL da API no frontend. Nenhum domínio antigo ou banco do autor é necessário.

O [guia de publicação](docs/PUBLICACAO.md) cobre domínio/HTTPS, PostgreSQL gerenciado, schema, backups, CORS, proxies e variáveis de produção. Para trocar de provedor de IA, pagamento ou comunicação, siga o [guia de integrações](docs/INTEGRACOES.md).

## Estrutura e decisões de desenvolvimento

```text
├── nexo-gestao-front/   # React, Vite, Nginx e testes Playwright
├── sistema-gestao/      # API Java, regras de negócio, integrações e testes
│   ├── db/             # Diagnósticos e migrações manuais documentadas
│   └── src/main/java/com/nexo/sistema_gestao/
│       ├── controller/ # Endpoints HTTP
│       ├── integration/ # Contratos de pagamento, IA e comunicação
│       ├── security/   # JWT, permissões e limites de requisição
│       └── service/    # Regras de estoque, vendas, indicadores e adaptadores
├── docs/               # Instalação, integrações e regras funcionais
└── compose.yaml        # Interface + API + PostgreSQL
```

O projeto demonstra uma aplicação completa entre interface, API e banco: autenticação com JWT/BCrypt, autorização no servidor, isolamento por empresa, validação de venda e estoque, uso de `BigDecimal` nos valores da venda, cache e testes automatizados. Os contratos separam os serviços externos das regras do agente e permitem evoluir as integrações sem vincular a instalação às contas do autor.

## Verificação

Na pasta `sistema-gestao`:

```powershell
.\mvnw.cmd clean verify
```

Na pasta `nexo-gestao-front`:

```sh
npm ci
npm run lint -- --deny-warnings
npm run build
npx playwright install chromium
npm run test:e2e
```

Os testes Java usam H2 em memória; os testes de interface simulam respostas HTTP. Não exigem credenciais reais nem disparam cobranças ou mensagens. A CI também verifica a instalação com os containers e PostgreSQL.

## Documentação complementar

- [Configuração das APIs e criação de adaptadores](docs/INTEGRACOES.md)
- [Hospedagem, banco, variáveis e operação](docs/PUBLICACAO.md)
- [Telegram: ativação, login e permissões](docs/TELEGRAM.md)
- [Uso em totem](docs/TOTEM.md)
- [Custos e margens](docs/MARGENS_E_CUSTOS.md)
- [Relatório contábil](docs/RELATORIO_CONTABIL.md)
- [Ranking por quantidade](docs/RANKING_QUANTIDADES.md)

Desenvolvido por [Pedro — Pehzinz](https://github.com/Pehzinz) como projeto de portfólio de desenvolvimento full stack.
