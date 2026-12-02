# APIs opcionais e pontos de extensão

A operação principal do Nexo Gestão precisa apenas de PostgreSQL, backend e frontend. Pagamento online, IA e comunicação são opcionais e começam desativados. Cada instalação usa as próprias contas e pode implementar provedores diferentes.

## Mapa do código

Os caminhos Java abaixo são relativos a `sistema-gestao/src/main/java/com/nexo/sistema_gestao/`.

| Responsabilidade | Arquivo |
| --- | --- |
| Contrato de IA | `integration/ProvedorIa.java` |
| Contrato de pagamento e tipos de pedido/cobrança/evento | `integration/GatewayPagamento.java` |
| Contrato de envio de mensagens | `integration/CanalComunicacao.java` |
| Metadados comuns dos adaptadores | `integration/IntegracaoExterna.java` |
| Implementações desativadas | `config/IntegracoesConfig.java` |
| Agente independente do provedor e cota de chamadas | `service/AgenteIaService.java` |
| Adaptador Gemini existente | `service/GeminiService.java` |
| Adaptador e registro do bot Telegram | `service/TelegramService.java`, `config/TelegramConfig.java` |
| Sessões e autenticação do Telegram | `service/TelegramSessaoService.java` |
| Consultas reutilizáveis do negócio | `service/ConsultaNegocioService.java` |
| Contexto da IA e consultas web | `controller/AgenteController.java` |
| Status das integrações para ADMIN | `controller/IntegracoesController.java` |
| Registro manual de vendas e regras de estoque | `controller/VendaController.java`, `service/VendaService.java`, `service/ControleEstoque.java` |

## Configuração padrão

```properties
AI_PROVIDER=none
PAYMENT_PROVIDER=none
COMMUNICATION_PROVIDER=none
```

Esses valores vêm dos exemplos `.env` e também são o padrão do código. Em `none`, não existe chamada externa de IA, cobrança ou mensagem. Os contratos de pagamento e comunicação desativados lançam erro 503 se forem chamados; não retornam aprovação ou entrega fictícia.

As antigas variáveis `BOT_TOKEN`, `TELEGRAM_ENABLED`, `GEMINI_API_KEY` e `GEMINI_MODEL` não ativam os adaptadores atuais. O nome de bot deixou de ser fixo no código. Retire as variáveis antigas do seu ambiente e, se desejar encerrar o uso de um bot antigo, revogue seu token na conta que o administra. Este repositório não modifica contas externas nem apaga históricos no Telegram.

Configure o `.env` da raiz ao usar Compose, ou as variáveis do processo Java ao hospedar separadamente. Reinicie/recrie a API após mudar a seleção. No Compose, use `docker compose up -d --build`; `restart` sozinho não reaplica variáveis do arquivo.

## IA: ativar Gemini ou trocar de provedor

### Usar o adaptador incluído

Crie sua chave e escolha um modelo disponível na sua conta. No ambiente do backend:

```properties
AI_PROVIDER=gemini
AI_API_KEY=sua_chave
AI_MODEL=modelo_disponivel_na_sua_conta
AI_DAILY_LIMIT=20
```

`AI_MODEL` é obrigatório e não tem um modelo remoto fixado como padrão. O adaptador chama `generateContent` com a chave em um cabeçalho HTTP, possui timeout de conexão de 5 segundos e de leitura de 20 segundos. Uma configuração selecionada sem chave/modelo válido impede a inicialização, evitando apresentar a integração como pronta.

O limite diário é global por instância Java, em memória, com virada do dia em `America/Sao_Paulo`. Ele conta tentativas, inclusive falhas do provedor, e reinicia com o processo. Para várias réplicas ou planos por cliente, implemente cotas persistidas/compartilhadas. A cota local não substitui os limites financeiros ou de uso da conta do provedor.

Os botões e comandos como `/estoque` usam consultas locais independentemente da IA. Perguntas livres usam `AgenteIaService`; o contexto é montado a partir da empresa do usuário autenticado. A IA recebe informações comerciais da empresa, como produtos, disponibilidade e resultados de vendas. Configure o serviço e o tratamento desses dados de acordo com a instalação. Respostas do modelo não gravam eventos, não alteram estoque e não confirmam pagamentos.

Referência: [API generateContent do Gemini](https://ai.google.dev/api/generate-content).

### Criar outro adaptador

Implemente `ProvedorIa` em uma classe Spring e condicione sua criação ao valor escolhido em `integrations.ai.provider`:

```java
@Component
@ConditionalOnProperty(name = "integrations.ai.provider", havingValue = "meu-provedor")
public class MeuProvedorIa implements ProvedorIa {
    // Injete aqui seu cliente HTTP/SDK e credenciais do ambiente do backend.
    // Implemente provedor(), configurada() e responder(String contexto).
}
```

O trecho mostra a estrutura; complete os métodos e o cliente antes de compilar. Use `AI_PROVIDER=meu-provedor`, mantenha apenas um bean `ProvedorIa` ativo e preserve o retorno textual. Para esse tipo de adaptador, não é necessário alterar o controlador nem o Telegram. Reutilize as variáveis `AI_API_KEY`/`AI_MODEL` ou documente as variáveis específicas do seu provedor.

## Comunicação: Telegram, WhatsApp ou outro canal

### Telegram incluído e desativado por padrão

1. Crie seu próprio bot pelo BotFather e obtenha token e nome.
2. Configure o backend:

```properties
COMMUNICATION_PROVIDER=telegram
TELEGRAM_BOT_TOKEN=token_do_seu_bot
TELEGRAM_BOT_USERNAME=MinhaEmpresa_bot
```

Use o nome sem `@`. A ausência de token ou nome válido impede iniciar o adaptador. O bot recebe mensagens por long polling; não exige um webhook público. Execute um receptor por token, com saída HTTPS liberada. Um webhook antigo configurado no mesmo bot deve ser removido antes de usar long polling, conforme a [documentação do Telegram](https://core.telegram.org/bots/faq#how-can-i-get-updates).

O login, comandos e limites estão em [TELEGRAM.md](TELEGRAM.md). O bot funciona com `AI_PROVIDER=none`: consultas estruturadas continuam disponíveis. Não é preciso configurar IA para consultar estoque pelo Telegram.

### Implementar WhatsApp

`COMMUNICATION_PROVIDER=whatsapp` **exige um novo adaptador**; não existe integração WhatsApp instalada, webhook exposto ou envio automático nessa versão.

Implemente `CanalComunicacao` e registre um bean com `@ConditionalOnProperty(name = "integrations.communication.provider", havingValue = "whatsapp")`. O contrato permite reutilizar o envio sem acoplar o restante do sistema ao SDK escolhido. Para receber mensagens, implemente também um controlador específico do provedor.

Na integração com a plataforma oficial, providencie a conta/aplicação, número e credenciais exigidos pelo provedor. O adaptador deve implementar envio, verificação do webhook, validação de assinatura, tratamento de eventos repetidos e associação entre contato, usuário e empresa. Antes de chamar `ConsultaNegocioService`, valide a identidade e as permissões da pessoa. Não aceite uma empresa informada no texto como autorização de acesso.

Exemplos de variáveis que **seu adaptador precisará ler**, conforme o provedor escolhido:

| Variável sugerida | Finalidade |
| --- | --- |
| `WHATSAPP_ACCESS_TOKEN` | Autenticação no serviço de envio |
| `WHATSAPP_PHONE_NUMBER_ID` | Identificação do número de origem |
| `WHATSAPP_VERIFY_TOKEN` | Verificação inicial do webhook |
| `WHATSAPP_APP_SECRET` | Validação da assinatura dos eventos |

Essas variáveis são sugestões para a implementação e ainda não são lidas pelo código. Não basta preenchê-las para enviar mensagens. Configure uma URL HTTPS para o webhook e libere no Spring Security somente as rotas necessárias, validando cada chamada do provedor antes de acessar dados. Aplique as exigências de mensagens/modelos da plataforma usada. Referência: [WhatsApp Business Platform](https://developers.facebook.com/documentation/business-messaging/whatsapp/about-the-platform).

O contrato atual seleciona um canal por instalação. Para operar vários canais ao mesmo tempo, implemente um roteador com identificação do canal e do destinatário e documente essa extensão.

## Pagamento: preparar a integração real

### Comportamento entregue

O PDV salva uma venda com a forma de pagamento escolhida após confirmação manual do operador. Não gera QR Code Pix, não cobra cartão, não valida saldo, não recebe confirmação bancária e não tem webhook de pagamento. Não há gateway comercial conectado.

`GatewayPagamento` já define:

- `Pedido`: empresa, referência interna do pedido, valor, moeda e chave de idempotência.
- `Cobranca`: identificador externo, status, URL de checkout e código Pix.
- `Evento`: identificadores do evento e cobrança, referência interna e status.
- `criarCobranca`, `consultarCobranca` e `verificarWebhook`, além dos metadados do adaptador.

Esses tipos são contratos Java; ainda não há entidades/tabelas para pedidos ou pagamentos. `verificarWebhook` recebe os bytes originais e cabeçalhos para que o adaptador valide a assinatura antes de interpretar o evento. As representações do provedor devem ser convertidas para os tipos do contrato.

### O que implementar

1. Crie um adaptador `GatewayPagamento` com cliente HTTP/SDK, timeouts, credenciais de sandbox e mapeamento dos estados do provedor. Condicione o bean a `integrations.payment.provider=meu-gateway`.
2. Persista pedidos e cobranças vinculados à empresa, referência interna, valor calculado **no servidor**, moeda, identificador externo e chave de idempotência. Não use o total enviado pelo navegador como fonte da cobrança.
3. Crie endpoints autenticados para iniciar e consultar a cobrança. Use a empresa da sessão e valide a propriedade do pedido. Faça chamadas externas fora das transações que bloqueiam o estoque.
4. Adapte o Caixa para exibir QR Code/link e o estado pendente. Defina a política de reserva/expiração do estoque enquanto o cliente paga.
5. Implemente uma rota específica de webhook com validação de assinatura sobre o corpo original. Essa rota não usa o JWT do usuário; ela autentica o provedor. Só então considere liberar a rota exata no Spring Security. Nenhuma rota de webhook está aberta nesta versão.
6. Resolva empresa/pedido pelo registro interno da cobrança e confirme referência, valor, moeda e estado. Não confie em `empresaId` enviado pelo visitante, em redirecionamento de sucesso ou em campos isolados de um evento.
7. Garanta idempotência de criação e processamento: repetições, retentativas e eventos fora de ordem não podem duplicar venda ou baixa de estoque. Registre a confirmação da venda e a atualização do pagamento em uma operação consistente. Trate pagamentos aprovados após expirar a reserva.
8. Implemente cancelamento, estorno, conciliação e tratamento de indisponibilidade de acordo com o provedor e a operação. Teste tudo em sandbox antes de usar credenciais reais.

`VendaController` e `VendaService.finalizarVenda` são os pontos atuais de registro manual e controle de estoque. **Não** finalize uma venda paga online apenas porque `criarCobranca` retornou um identificador. O checkout deve distinguir criar cobrança de confirmar recebimento.

Exemplos de variáveis para o novo adaptador:

```properties
# Somente depois de implementar o adaptador e o fluxo acima.
PAYMENT_PROVIDER=meu-gateway
PAYMENT_API_KEY=credencial_do_seu_gateway
PAYMENT_WEBHOOK_SECRET=segredo_de_validacao_do_provedor
```

Somente `PAYMENT_PROVIDER` já é lida pelo núcleo. O adaptador precisa ler as demais variáveis com `@Value` ou propriedades tipadas. Atualmente, o único valor de pagamento entregue é `none`; selecionar um nome sem fornecer o bean correspondente faz a aplicação falhar na inicialização, sem ativar uma cobrança falsa.

### Variáveis de novos adaptadores no Compose

O Compose passa explicitamente ao container as variáveis definidas em `api.environment`. Para adicionar credenciais de um adaptador novo, acrescente-as nesse bloco ou em um `compose.override.yaml`, usando referências a segredos do ambiente:

```yaml
services:
  api:
    environment:
      PAYMENT_API_KEY: ${PAYMENT_API_KEY:?Configure a chave do seu adaptador}
      PAYMENT_WEBHOOK_SECRET: ${PAYMENT_WEBHOOK_SECRET:?Configure o segredo do webhook}
```

Inclua apenas as variáveis necessárias ao adaptador implementado. Informar um novo valor no `.env` da raiz, sozinho, não o disponibiliza automaticamente ao container. Em serviços Java hospedados separadamente, configure essas variáveis diretamente no ambiente do backend.

## Conferir a configuração

`GET /api/integracoes` exige JWT com perfil **ADMIN** e retorna somente metadados:

```json
{
  "ia": { "provedor": "none", "configurada": false },
  "pagamento": { "provedor": "none", "configurada": false },
  "comunicacao": { "provedor": "none", "configurada": false }
}
```

`configurada` informa a presença/configuração do adaptador. Não representa teste de conectividade, saldo, autorização da conta externa ou garantia de entrega. Nenhuma chave, token ou endereço privado aparece na resposta. A tela do Agente usa esse status para distinguir consultas locais de IA configurada.

Os testes cobrem desativação por padrão, isolamento das variáveis antigas, identidade configurável do bot, seleção de adaptador, cota e tratamento de falhas da IA e proteção do status por perfil. Chamadas Gemini são simuladas nos testes. Envio real, pagamento e webhooks precisam de testes específicos do provedor quando forem ativados/implementados.
