// Executar apenas contra uma instalação local descartável criada para verificação.
import assert from 'node:assert/strict';
import { randomBytes, randomInt } from 'node:crypto';

const base = process.env.SMOKE_BASE_URL || 'http://127.0.0.1:8088';
assert.ok(['127.0.0.1', 'localhost'].includes(new URL(base).hostname), 'Use um ambiente local descartável.');

async function call(path, { method = 'GET', body, token, status = 200 } = {}) {
  const response = await fetch(base + path, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    ...(body ? { body: JSON.stringify(body) } : {}),
    signal: AbortSignal.timeout(15000),
  });
  assert.equal(response.status, status, `${method} ${path}`);
  return response;
}

assert.deepEqual(await (await call('/api/health')).json(), { status: 'UP' });
for (const path of ['/', '/dashboard', '/caixa']) {
  assert.match(await (await call(path)).text(), /<div id="root"><\/div>/, `SPA: ${path}`);
}
await call('/api/integracoes', { status: 401 });

const digits = count => Array.from({ length: count }, () => randomInt(10)).join('');
const cnpj = digits(14);
const cpf = digits(11);
const senha = randomBytes(24).toString('hex');
await call('/api/registro', { method: 'POST', status: 201, body: {
  nomeEmpresa: 'Empresa fictícia de verificação', cnpj,
  nomeAdmin: 'Administrador fictício', cpfAdmin: cpf, senhaAdmin: senha,
} });
const login = await (await call('/api/login', { method: 'POST', body: { cnpj, cpf, senha } })).json();
assert.equal(typeof login.token, 'string');
assert.equal(login.perfil, 'ADMIN');
const integracoes = await (await call('/api/integracoes', { token: login.token })).json();
assert.deepEqual(integracoes, {
  ia: { provedor: 'none', configurada: false },
  pagamento: { provedor: 'none', configurada: false },
  comunicacao: { provedor: 'none', configurada: false },
});
assert.deepEqual(await (await call('/api/produtos', { token: login.token })).json(), []);
console.log('Compose validado: proxy, rotas da SPA, PostgreSQL, cadastro/login e integrações desativadas.');
