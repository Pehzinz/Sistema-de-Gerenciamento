# Instalação, hospedagem e banco de dados

Este guia descreve uma **instalação nova**, independente da antiga hospedagem no Railway. Não há domínio público ativo, banco compartilhado, conta de demonstração ou credenciais do autor a reutilizar. O início rápido com Docker está no [README](../README.md#instalação-com-docker).

## Escolha a forma de hospedar

| Opção | O que provisionar | Como conectar |
| --- | --- | --- |
| Servidor/VPS com Docker | Docker Compose, disco persistente, domínio e proxy HTTPS | Use `compose.yaml`; o Nginx entrega a interface e encaminha `/api` |
| Serviços separados | Serviço Java/container, hospedagem estática e PostgreSQL gerenciado | Defina as variáveis do backend e compile o frontend com `VITE_API_URL` |
| Desenvolvimento local | JDK 21, Node 24 e PostgreSQL | Use os arquivos `.env.example` de cada aplicação |

Não é necessário contratar um provedor específico. Escolha recursos, região, limites e backup de acordo com sua operação. Este repositório não cria contas nem provisiona serviços na nuvem.

## Servidor com Docker Compose

1. Clone o repositório, copie `.env.example` da raiz para `.env` e preencha os segredos conforme o README.
2. Execute `docker compose config --quiet` e `docker compose up -d --build --wait`.
3. Verifique `http://localhost:8088/api/health` e faça o cadastro inicial pela interface.
4. Configure um proxy HTTPS na entrada do servidor encaminhando o seu domínio para `127.0.0.1:8088`. O Compose publica essa porta apenas no host local.
5. Defina `CORS_ALLOWED_ORIGINS=https://gestao.seu-dominio.com` e recrie a API. Quando tudo usa a mesma origem, deixe o build do frontend com `VITE_API_URL` vazio, como no Compose.
6. Configure os proxies confiáveis e o limite de requisições na entrada, conforme a seção de proxies abaixo.
7. Prepare backup do volume do PostgreSQL e teste uma restauração antes de usar dados importantes.

O frontend depende da API saudável; a API aguarda o PostgreSQL aceitar conexões. O endpoint público `GET /api/health` responde apenas `{"status":"UP"}` para indicar que o processo HTTP está em execução. Ele não verifica serviços externos nem garante a disponibilidade contínua do banco.

O volume `postgres_data` mantém os dados entre reinícios. `docker compose down` preserva esse volume. Não remova volumes para atualizar versões. Mudar `POSTGRES_PASSWORD`, usuário ou banco no `.env` não modifica automaticamente uma instância PostgreSQL já inicializada; altere as credenciais no banco e na aplicação de forma coordenada.

Referência: [dependências e healthchecks do Compose](https://docs.docker.com/compose/how-tos/startup-order).

## API e frontend em serviços separados

**API:** use `sistema-gestao` como contexto de build do Dockerfile, ou compile com `bash mvnw clean package` nessa pasta e execute `java -jar target/sistema-gestao-0.0.1-SNAPSHOT.jar`. O container inclui Java 21, escuta `PORT` (8080 por padrão) e roda sem usuário root. Configure o caminho de healthcheck como `/api/health`.

**Frontend:** use `nexo-gestao-front` como diretório do projeto, execute `npm ci` e `npm run build`, e publique `dist`. Configure `VITE_API_URL=https://api.seu-dominio.com` **antes** do build. O host estático deve redirecionar rotas como `/dashboard` e `/caixa` para `index.html`. Não use `npm run dev` em produção.

O Dockerfile do frontend incluído é pensado para o Compose: seu Nginx procura o hostname interno `api`. Para usar a imagem isoladamente com outra API, adapte `nginx.conf` ou utilize uma hospedagem estática para `dist`. Variáveis `VITE_` entram no JavaScript público, conforme a [documentação do Vite](https://vite.dev/guide/env-and-mode).

## Variáveis de configuração

No Compose, use o `.env` da **raiz**. Para iniciar o Java manualmente a partir de `sistema-gestao`, use o `.env` dessa pasta, baseado no exemplo do backend. São alternativas de execução; não é necessário manter os dois arquivos sincronizados para usar apenas uma delas.

O backend importa `.env` como Java Properties: escreva `CHAVE=valor` sem aspas. Use caminhos com `/` para certificados. Em hospedagens gerenciadas, informe as variáveis no painel/gerenciador de segredos; elas prevalecem sobre o arquivo. Referência: [configuração externa do Spring Boot](https://docs.spring.io/spring-boot/reference/features/external-config.html).

| Variável | Uso | Padrão ou observação |
| --- | --- | --- |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Provisionamento do PostgreSQL no Compose | Banco/usuário `nexo`; senha obrigatória |
| `HTTP_PORT`, `POSTGRES_PORT` | Portas locais do Compose | 8088 e 5432 |
| `DB_URL` | Conexão JDBC da API | Obrigatória na execução sem Compose; no Compose usa o serviço `db` |
| `DB_USER`, `DB_PASSWORD` | Credenciais JDBC | Obrigatórias; no Compose derivam das variáveis PostgreSQL |
| `JWT_SECRET` | Assinatura dos tokens | Obrigatório, aleatório e com pelo menos 32 bytes |
| `PORT` | Porta HTTP da API | 8080 |
| `CORS_ALLOWED_ORIGINS` | Origens exatas da interface, separadas por vírgula | Local: `http://localhost:5173,http://localhost:3000` |
| `DB_DDL_AUTO` | Estratégia de schema do Hibernate | `update`; em produção evolua para migrações revisadas e `validate` |
| `DB_POOL_SIZE`, `DB_POOL_MIN_IDLE` | Conexões por instância Java | 5 e 1 |
| `TRUSTED_PROXY_PATTERN` | Regex dos endereços dos proxies confiáveis | `(?!)`, nenhum proxy confiável |
| `AI_PROVIDER`, `PAYMENT_PROVIDER`, `COMMUNICATION_PROVIDER` | Seleção das integrações | `none`; veja [INTEGRACOES.md](INTEGRACOES.md) |
| `VITE_API_URL` | URL pública da API no build do frontend | Local 8080; em produção, vazio usa `/api` na mesma origem |

Trocar `JWT_SECRET` invalida as sessões existentes. Nunca versione arquivos `.env`, dumps com dados pessoais ou tokens. Os Dockerfiles excluem arquivos `.env` do contexto de build; as credenciais são fornecidas na execução.

## PostgreSQL local ou gerenciado

Para uma instalação fora do Compose, crie um banco e usuário exclusivos para a aplicação. Exemplo de URL:

```properties
DB_URL=jdbc:postgresql://HOST:5432/nexo
DB_USER=usuario_da_aplicacao
DB_PASSWORD=sua_senha
```

Essa URL é usada pelo **backend**. O navegador nunca se conecta diretamente ao banco. Use a rede privada do provedor quando disponível. Para conexões remotas com TLS, utilize os parâmetros e certificados fornecidos pelo serviço; com validação completa:

```properties
DB_URL=jdbc:postgresql://HOST:5432/nexo?sslmode=verify-full&sslrootcert=/app/certs/ca.crt
```

Monte o certificado público nesse caminho no container, ou disponibilize-o no servidor Java. O Dockerfile não inclui certificados de um banco específico. Uma URL `postgres://...` fornecida pelo host precisa ser convertida para o formato JDBC, com usuário/senha em campos separados. Confira os parâmetros na [documentação do driver PostgreSQL](https://jdbc.postgresql.org/documentation/ssl/).

Se usar um pooler, copie host, porta e usuário exatos do painel. Some as conexões de todas as réplicas e respeite a capacidade do banco. Um banco Supabase também pode ser usado por JDBC; ele é opcional e não há dependência da Data API no código.

### Tabelas e evolução do schema

Em um banco novo, `DB_DDL_AUTO=update` cria as tabelas das entidades JPA. Isso facilita a demonstração e o primeiro uso. Não existe carga automática de dados, conta padrão ou restauração do banco antigo.

Para produção, valide o schema em staging, mantenha backup e adote migrações versionadas conforme sua operação; só então use `DB_DDL_AUTO=validate`. Não configure `create` ou `create-drop` em um banco com dados que precisam ser preservados.

A pasta `sistema-gestao/db` contém diagnósticos e migrações **manuais**, que não são executados automaticamente. `001_hardening.sql` adiciona índices/restrições a tabelas já existentes; `002_custos_produtos.sql` adiciona colunas de custo a bases antigas. Esses arquivos não substituem uma migração inicial completa. Leia cada script e execute somente o que se aplica à sua base, após backup e revisão.

### Backup e atualização

Agende backups usando as ferramentas do banco/provedor e teste restauração em um banco separado. Para PostgreSQL em Docker, o utilitário `pg_dump` já está no container `db`; exporte backups para um destino protegido e externo ao volume da aplicação. Guarde também os arquivos de mídia na conta do serviço de imagens.

Antes de atualizar, confira as mudanças de schema e faça backup. Atualize o código e execute `docker compose up -d --build --wait`. Confira cadastro/login, registro de venda, estoque e relatórios depois da atualização.

## Proxies e limites de login

O backend limita tentativas de autenticação por IP. Cinco senhas incorretas bloqueiam a conta por 15 minutos, tanto na web quanto no Telegram. Os contadores por IP ficam na memória de cada instância; para múltiplas réplicas, configure limites compartilhados no proxy de entrada.

Sem proxy confiável, a API ignora `X-Forwarded-For`. No Compose, configure `TRUSTED_PROXY_PATTERN` com uma regex que corresponda **somente** ao endereço/rede interna do Nginx, usando uma rede de containers controlada. O Nginx do repositório substitui o cabeçalho de origem pelo IP de quem se conecta a ele. Se houver outro proxy à frente, configure também o Nginx para reconhecer apenas esse proxy antes de repassar o IP real. Sem isso, vários clientes podem compartilhar o mesmo contador.

Não use uma regex universal para aceitar cabeçalhos de qualquer origem. Referência: [Remote IP Valve do Tomcat](https://tomcat.apache.org/tomcat-11.0-doc/config/valve.html#Remote_IP_Valve).

## Integrações e mídia

IA e comunicação podem ser ativadas independentemente. Pagamento online e WhatsApp exigem implementar os adaptadores e os fluxos descritos em [INTEGRACOES.md](INTEGRACOES.md). No padrão `none`, o sistema não faz cobranças, não envia mensagens e não chama provedores de IA.

Para upload de fotos, configure `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY` e `CLOUDINARY_API_SECRET` no backend. Sem essas variáveis, o upload responde 503 e os demais recursos continuam disponíveis. Os uploads usam assinatura gerada no servidor; não é necessário expor o segredo no frontend. Trocar de conta configura os próximos uploads e não transfere imagens antigas. Referência: [assinaturas do Cloudinary](https://cloudinary.com/documentation/authentication_signatures).

## Diagnóstico rápido

| Sintoma | O que conferir |
| --- | --- |
| Compose pede um segredo | Preencha o `.env` da raiz e rode `docker compose config --quiet` |
| API não inicia | URL/credenciais/permissões do PostgreSQL, segredo JWT e log de inicialização |
| Porta já ocupada | Ajuste `HTTP_PORT`/`POSTGRES_PORT`; no modo manual, `PORT` e `VITE_API_URL` |
| Interface recebe 404/HTML ao chamar API | Proxy de `/api` ou `VITE_API_URL` no build |
| Atualizar `/dashboard` retorna 404 | Fallback de rotas para `index.html` na hospedagem estática |
| Erro de CORS | Origem exata, esquema HTTPS e porta em `CORS_ALLOWED_ORIGINS` |
| Provedor selecionado não inicia | Credenciais faltando ou adaptador ainda não implementado |
| Upload indisponível | As três variáveis Cloudinary no backend |

Os documentos de auditoria e diagnósticos anteriores registram a evolução do projeto e podem citar a infraestrutura antiga. Para uma instalação nova, utilize este guia e os exemplos de ambiente atuais.
