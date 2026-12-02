# Telegram e consultas do Agente

O adaptador Telegram está incluído como opção e começa desligado. Cada instalação usa seu próprio bot. Não existe nome de bot ou token pessoal configurado como padrão.

## Ativação

Crie um bot pelo BotFather. No ambiente do backend (ou no `.env` da raiz para Compose), configure:

```properties
COMMUNICATION_PROVIDER=telegram
TELEGRAM_BOT_TOKEN=token_do_seu_bot
TELEGRAM_BOT_USERNAME=MinhaEmpresa_bot
```

Use o nome sem `@` e recrie/reinicie a API. Para desativar, volte para `COMMUNICATION_PROVIDER=none` e recrie a API. As antigas variáveis `TELEGRAM_ENABLED` e `BOT_TOKEN` não são utilizadas. O registro do receptor acontece uma única vez e sua sessão é encerrada no desligamento do backend.

O adaptador usa long polling, com acesso de saída HTTPS ao Telegram e um receptor por token. Se esse mesmo bot já tinha um webhook, remova-o pela API oficial antes de usar long polling. Não é necessária alteração no schema do banco. Referência: [recebimento de atualizações no Telegram](https://core.telegram.org/bots/faq#how-can-i-get-updates).

## Login e troca de empresa

1. Abra uma conversa privada com **o bot criado por você** e envie `/start`.
2. Informe CNPJ, CPF e senha em mensagens separadas. CNPJ e CPF aceitam pontuação.
3. O bot confirma o usuário e a empresa ativa. As consultas usam essa empresa.
4. `/trocar_empresa` e `/trocar_usuario` encerram o acesso anterior e exigem outra autenticação. O usuário precisa estar cadastrado na empresa escolhida.
5. Use `/sair` para encerrar. `/login` e `/start` também reiniciam o login.

O bot tenta apagar a mensagem de senha e não registra seu conteúdo nem o encaminha à IA. A exclusão pode falhar; a senha é transmitida como mensagem ao Telegram. Respostas já recebidas continuam no histórico do chat após sair ou trocar de empresa. Para uma implantação com outra forma de autenticação, adapte `TelegramSessaoService` antes de ativar o bot.

A sessão expira após 15 minutos sem uso ou duas horas após autenticar. Reiniciar o processo encerra os acessos. O bot não recebe um evento quando a pessoa apenas abre/fecha o chat. Sessões e limites por chat ficam em memória; múltiplas réplicas exigem estado compartilhado e uma estratégia de recepção das mensagens.

Cada chat pode tentar cinco senhas por janela de 15 minutos. Cinco senhas incorretas na mesma conta bloqueiam o login por 15 minutos na web e no bot. Antes de consultar, o servidor verifica a existência da conta/empresa, perfil atual e versão da senha.

## Permissões

| Perfil | Consultas |
| --- | --- |
| ADMIN | Estoque, promoções, alertas, resumo, vendas, ranking, tendências, agenda, equipe e IA opcional |
| COLABORADOR | Estoque, promoções e alertas de estoque |

Grupos e canais são ignorados. A empresa não é escolhida pelo texto de uma pergunta à IA. Use `/ajuda` para listar os comandos permitidos ao seu perfil.

## IA e consultas diretas

O Telegram funciona com `AI_PROVIDER=none`. Comandos como `/estoque` e `/vendas` usam `ConsultaNegocioService` sem chamadas ao modelo. Perguntas livres de administradores passam por `AgenteIaService` quando um provedor de IA é configurado. Veja [INTEGRACOES.md](INTEGRACOES.md).

Na interface web, `GET /api/agente/consultas/{comando}` atende os atalhos e comandos digitados, e `POST /api/agente/perguntar` atende perguntas livres e reconhece comandos para compatibilidade. Essas rotas exigem ADMIN. A empresa é obtida do usuário autenticado no servidor.

## Verificação após ativar

- Envie `/start`: o bot deve pedir CNPJ. Antes do login, `/estoque` não pode revelar produtos.
- Entre em duas empresas diferentes e confira que as consultas usam apenas a empresa autenticada.
- Confira as restrições de colaborador e a saída com `/sair`.
- Com a IA desligada, confirme que `/estoque` funciona e perguntas livres explicam que a IA é opcional.
- Se houver conflito de recepção, verifique se outro processo ou webhook usa o mesmo token.

Os testes automatizados usam dados fictícios e não enviam mensagens reais. Confira envio e tentativa de exclusão da senha no seu bot após configurar a integração.
