/**
 * Verificação em navegador real.
 *
 * Existe porque, neste projeto, os bugs que teriam chegado ao avaliador não foram encontrados
 * pelos testes automatizados — foram encontrados renderizando a aplicação (ver
 * `docs/05-execucoes-de-testes-ia.md`, rodadas R6 e R9). Aqui a aplicação é exercitada como um
 * usuário a exercitaria: pelo nginx, com CSP ativa, com autenticação de verdade.
 *
 * Falha (código de saída 1) se qualquer checagem falhar, se houver erro de console ou se alguma
 * requisição falhar. Erro de console silencioso já escondeu um bug visual grave neste projeto.
 *
 * Execute por `scripts/e2e.sh`, que cuida do container e das variáveis.
 */
import { chromium } from 'playwright';

const BASE = process.env.BASE_URL ?? 'http://localhost:4200';
const OUT = process.env.OUTPUT_DIR ?? '/out';
const EMAIL = process.env.DEMO_EMAIL;
const PASSWORD = process.env.DEMO_PASSWORD;

if (!EMAIL || !PASSWORD) {
  console.error('DEMO_EMAIL e DEMO_PASSWORD são obrigatórios (leia-os do .env).');
  process.exit(2);
}

let failures = 0;
const consoleErrors = [];
const failedRequests = [];

function check(label, ok, detail = '') {
  if (!ok) failures++;
  console.log(`${ok ? '  ok ' : 'FALHA'} ${label}${detail ? ` — ${detail}` : ''}`);
}

function section(title) {
  console.log(`\n▸ ${title}`);
}

/** Trechos do roteiro em que erros HTTP são esperados (login errado, token forjado). */
let expectingHttpErrors = false;

const browser = await chromium.launch();
const context = await browser.newContext({ viewport: { width: 1440, height: 950 }, locale: 'pt-BR' });
const page = await context.newPage();

// O navegador registra no console todo HTTP >= 400. Como o roteiro provoca 401 de propósito
// (senha errada, token forjado), esses trechos são marcados e ignorados — o que interessa é o
// erro de console inesperado, que foi o sintoma do bug de CSP na rodada R9.
page.on('console', (m) => {
  if (m.type() === 'error' && !expectingHttpErrors) {
    consoleErrors.push(m.text());
  }
});
page.on('requestfailed', (r) => {
  // Requisição abortada por navegação é ruído do próprio roteiro, não defeito da aplicação.
  if (r.failure()?.errorText !== 'net::ERR_ABORTED') {
    failedRequests.push(`${r.method()} ${r.url()} :: ${r.failure()?.errorText}`);
  }
});

page.on('response', (r) => {
  if (r.status() >= 400 && !expectingHttpErrors) {
    failedRequests.push(`HTTP ${r.status()} ${r.url()}`);
  }
});

async function shot(name, fullPage = true) {
  await page.screenshot({ path: `${OUT}/${name}.png`, fullPage });
}

// ---------------------------------------------------------------------------
section('Autenticação');

expectingHttpErrors = true;

await page.goto(`${BASE}/vehicles`, { waitUntil: 'networkidle' });
await page.waitForTimeout(600);
check('rota protegida redireciona para o login', page.url().includes('/login'));
check('destino preservado para voltar depois', page.url().includes('redirectTo'));
check('login não expõe a navegação', (await page.locator('mat-sidenav').count()) === 0);
await shot('01-login');

await page.fill('input[type=email]', EMAIL);
await page.fill('input[type=password]', 'senha-propositalmente-errada');
await page.click('button[type=submit]');
await page.waitForSelector('.error', { timeout: 8000 });
check('credencial inválida mostra erro', (await page.locator('.error').innerText()).includes('inválidos'));
check('permanece no login após erro', page.url().includes('/login'));
await shot('02-login-erro');

await page.fill('input[type=password]', PASSWORD);
await page.click('button[type=submit]');
await page.waitForURL('**/vehicles', { timeout: 15000 });
expectingHttpErrors = false;

check('login leva ao destino original', page.url().endsWith('/vehicles'));
await page.waitForSelector('tbody tr', { timeout: 15000 });
check('lista carrega com o token', (await page.locator('tbody tr').count()) > 0);

await page.reload({ waitUntil: 'networkidle' });
await page.waitForTimeout(800);
check('sessão sobrevive ao recarregar', !page.url().includes('/login'));

await page.goto(`${BASE}/login`, { waitUntil: 'networkidle' });
await page.waitForTimeout(600);
check('quem já entrou não volta ao login', page.url().includes('/dashboard'));

// ---------------------------------------------------------------------------
section('Telas mínimas (R7)');

const screens = [
  { path: '/dashboard', name: '03-dashboard', waitFor: '.kpi-value' },
  { path: '/vehicles', name: '04-veiculos', waitFor: 'tbody tr' },
  { path: '/vehicles/new', name: '05-veiculo-form', waitFor: 'form' },
  { path: '/customers', name: '06-clientes', waitFor: 'tbody tr' },
  { path: '/customers/new', name: '07-cliente-form', waitFor: 'form' },
  { path: '/opportunities', name: '08-oportunidades', waitFor: 'tbody tr' },
  { path: '/opportunities/new', name: '09-oportunidade-form', waitFor: 'form' },
];

for (const screen of screens) {
  await page.goto(BASE + screen.path, { waitUntil: 'networkidle' });
  let rendered = true;
  try {
    await page.waitForSelector(screen.waitFor, { timeout: 12000 });
  } catch {
    rendered = false;
  }
  await page.waitForTimeout(400);
  await shot(screen.name);
  check(`${screen.path} renderiza`, rendered, rendered ? '' : `sem "${screen.waitFor}"`);
}

// Tela de detalhes: diálogo aberto pela linha da tabela
await page.goto(`${BASE}/vehicles`, { waitUntil: 'networkidle' });
await page.waitForSelector('tbody tr', { timeout: 12000 });
await page.locator('tbody tr').first().click();
const dialogOpened = await page
  .waitForSelector('mat-dialog-container', { timeout: 8000 })
  .then(() => true)
  .catch(() => false);
await page.waitForTimeout(700);
await shot('10-detalhe', false);
check('tela de detalhes abre em diálogo', dialogOpened);
await page.keyboard.press('Escape');

// ---------------------------------------------------------------------------
section('Validação de formulário');

await page.goto(`${BASE}/vehicles/new`, { waitUntil: 'networkidle' });
await page.locator('button[type=submit]').click();
await page.waitForTimeout(600);
const markedFields = await page.locator('mat-error').count();
await shot('11-validacao');
check('enviar vazio marca os obrigatórios', markedFields >= 6, `${markedFields} campos marcados`);

// ---------------------------------------------------------------------------
section('Interface em pt-BR');

await page.goto(`${BASE}/vehicles`, { waitUntil: 'networkidle' });
await page.waitForSelector('tbody tr', { timeout: 12000 });
const bodyText = await page.locator('body').innerText();
check('paginador traduzido', bodyText.includes('Itens por página'));
check('sem "Items per page" em inglês', !bodyText.includes('Items per page'));
check('valores em real', /R\$\s?\d/.test(bodyText));
check(
  'sem identificador técnico visível',
  !/\b(NEW_LEAD|IN_NEGOTIATION|PROPOSAL_SENT|USED_CAR|NEW_CAR)\b/.test(bodyText),
);

// ---------------------------------------------------------------------------
section('Responsividade');

const mobile = await browser.newContext({
  viewport: { width: 390, height: 844 },
  isMobile: true,
  locale: 'pt-BR',
  storageState: await context.storageState(),
});
const mpage = await mobile.newPage();
mpage.on('console', (m) => m.type() === 'error' && consoleErrors.push(`[mobile] ${m.text()}`));

for (const [path, name] of [
  ['/dashboard', '12-mobile-dashboard'],
  ['/vehicles', '13-mobile-veiculos'],
]) {
  await mpage.goto(BASE + path, { waitUntil: 'networkidle' });
  await mpage.waitForTimeout(900);
  await mpage.screenshot({ path: `${OUT}/${name}.png`, fullPage: true });
  const overflow = await mpage.evaluate(
    () => document.documentElement.scrollWidth > window.innerWidth + 1,
  );
  check(`${path} sem rolagem horizontal no celular`, !overflow);
}

await mpage.locator('button[aria-label="Abrir menu de navegação"]').click();
await mpage.waitForTimeout(700);
await mpage.screenshot({ path: `${OUT}/14-mobile-menu.png` });
check('gaveta abre sobreposta no celular', (await mpage.locator('mat-sidenav').isVisible()));

// ---------------------------------------------------------------------------
section('Logout e sessão expirada');

expectingHttpErrors = true;
await page.goto(`${BASE}/dashboard`, { waitUntil: 'networkidle' });
await page.click('button[aria-label^="Menu do usuário"]');
await page.waitForTimeout(500);
check('menu identifica o usuário', (await page.locator('.user-info').innerText()).includes(EMAIL));
await page.click('button:has-text("Sair")');
await page.waitForTimeout(900);
check('logout leva ao login', page.url().includes('/login'));
check('token some do armazenamento', (await page.evaluate(() => localStorage.getItem('crm.token'))) === null);

await page.evaluate(() => localStorage.setItem('crm.token', 'token-forjado'));
await page.goto(`${BASE}/vehicles`, { waitUntil: 'networkidle' });
await page.waitForTimeout(1500);
check('token forjado encerra a sessão', page.url().includes('/login'));
check('avisa que a sessão expirou', page.url().includes('expired'));

await browser.close();

// ---------------------------------------------------------------------------
console.log('\n────────────────────────────────────────');
if (consoleErrors.length) {
  console.log(`Erros de console (${consoleErrors.length}):`);
  consoleErrors.forEach((e) => console.log(`  ${e}`));
  failures += consoleErrors.length;
} else {
  console.log('Erros de console: nenhum');
}

if (failedRequests.length) {
  console.log(`Requisições com falha (${failedRequests.length}):`);
  failedRequests.forEach((r) => console.log(`  ${r}`));
  failures += failedRequests.length;
} else {
  console.log('Requisições com falha: nenhuma');
}

console.log(`Capturas em ${OUT}`);
console.log(failures === 0 ? '\nTUDO OK' : `\n${failures} PROBLEMA(S)`);
process.exit(failures === 0 ? 0 : 1);
