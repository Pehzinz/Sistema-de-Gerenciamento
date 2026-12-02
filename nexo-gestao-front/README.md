# Interface do Nexo Gestão

Aplicação React/Vite do sistema de gestão. Consulte o [README principal](../README.md) para recursos, instalação completa e acesso inicial, e o [guia de publicação](../docs/PUBLICACAO.md) para hospedagem.

## Desenvolvimento

Com a API Java e o PostgreSQL configurados:

```sh
cp .env.example .env.local
npm ci
npm run dev
```

No PowerShell, use `Copy-Item .env.example .env.local`. A interface abre em `http://localhost:5173`; por padrão, a API fica em `http://localhost:8080`.

## Build

```sh
npm run lint -- --deny-warnings
npm run build
npx playwright install chromium
npm run test:e2e
```

Publique `dist` e configure fallback das rotas para `index.html`. `VITE_API_URL` é pública e incorporada durante o build. Sem ela, o build de produção usa `/api` na mesma origem; configure um proxy para o backend. Não há endereço de uma hospedagem antiga como fallback.

O `Dockerfile` e o `nginx.conf` desta pasta são usados pelo Compose da raiz, que disponibiliza o backend pelo hostname interno `api`.
