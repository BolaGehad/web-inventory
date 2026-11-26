const BASE = process.env.E2E_BASE_URL || 'http://localhost:5173';
const EMAIL = process.env.E2E_EMAIL || 'admin@apexinventory.local';
const PASSWORD = process.env.E2E_PASSWORD || 'ApexManualAdmin123!';

function assert(cond, msg) {
  if (!cond) throw new Error(`E2E assertion failed: ${msg}`);
}

async function req(path, { method = 'GET', token, branchId, body } = {}) {
  const url = path.startsWith('/api/') ? `${BASE}${path}` : `${BASE}/api/v1${path}`;
  const res = await fetch(url, {
    method,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...(branchId ? { 'X-Branch-Id': branchId } : {}),
    },
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });
  const text = await res.text();
  let json = null;
  try { json = text ? JSON.parse(text) : null; } catch {}
  return { status: res.status, json, text };
}

async function main() {
  const runId = Date.now().toString().slice(-6);
  console.log(`Starting E2E test against ${BASE} (run ${runId})...`);

  // 1. Login
  const login = await req('/auth/login', { method: 'POST', body: { email: EMAIL, password: PASSWORD } });
  assert(login.status === 200 && login.json?.accessToken, `Login failed: ${login.status} ${login.text}`);
  let token = login.json.accessToken;
  console.log('1. Login OK');

  // 2. Profile view & update
  const me = await req('/auth/me', { token });
  assert(me.status === 200 && me.json.email === EMAIL, `GET /auth/me failed: ${me.status}`);
  const origName = me.json.displayName;
  const upd = await req('/auth/me', { method: 'PATCH', token, body: { displayName: `E2E Admin ${runId}` } });
  assert(upd.status === 200 && upd.json.displayName === `E2E Admin ${runId}`, `PATCH /auth/me failed: ${upd.status}`);
  await req('/auth/me', { method: 'PATCH', token, body: { displayName: origName } });
  console.log('2. Profile view & edit OK');

  // 3. Change password & restore
  const tempPass = `TempPass-${runId}-123!`;
  const chg = await req('/auth/change-password', { method: 'POST', token, body: { currentPassword: PASSWORD, newPassword: tempPass } });
  assert(chg.status === 204, `Change password failed: ${chg.status} ${chg.text}`);
  const oldLogin = await req('/auth/login', { method: 'POST', body: { email: EMAIL, password: PASSWORD } });
  assert(oldLogin.status === 401, `Old password should fail with 401, got ${oldLogin.status}`);
  const newLogin = await req('/auth/login', { method: 'POST', body: { email: EMAIL, password: tempPass } });
  assert(newLogin.status === 200, `New password login failed: ${newLogin.status}`);
  token = newLogin.json.accessToken;
  const restore = await req('/auth/change-password', { method: 'POST', token, body: { currentPassword: tempPass, newPassword: PASSWORD } });
  assert(restore.status === 204, `Restore password failed: ${restore.status}`);
  console.log('3. Password change & re-login OK');

  // 4. Branches
  const branches = await req('/branches', { token });
  assert(branches.status === 200 && branches.json.length >= 1, `GET /branches failed: ${branches.status}`);
  const mainBranch = branches.json.find(b => b.code === 'MAIN') || branches.json[0];
  console.log(`4. Active branch: ${mainBranch.name} (${mainBranch.code})`);

  // 5. Category + Product with unitPrice & minimumQuantity
  const cat = await req('/categories', { method: 'POST', token, body: { name: `E2E Cat ${runId}`, description: 'E2E test' } });
  assert(cat.status === 201, `Create category failed: ${cat.status} ${cat.text}`);
  const prod = await req('/products', {
    method: 'POST',
    token,
    branchId: mainBranch.id,
    body: {
      categoryId: cat.json.id,
      sku: `E2E-${runId}`,
      name: `E2E Olive Oil ${runId}`,
      description: 'Cold pressed',
      unitPrice: 24.5,
      minimumQuantity: 5,
    },
  });
  assert(prod.status === 201 && Number(prod.json.minimumQuantity) === 5 && Number(prod.json.unitPrice) === 24.5,
    `Create product failed: ${prod.status} ${prod.text}`);
  console.log('5. Category & Product (price=24.50, min=5) OK');

  // 6. Stock In -> IN_STOCK
  const stockIn = await req('/stock-movements', {
    method: 'POST', token, branchId: mainBranch.id,
    body: { productId: prod.json.id, movementType: 'STOCK_IN', quantity: 10, reference: `PO-${runId}`, reason: 'Initial delivery' },
  });
  assert(stockIn.status === 201 && stockIn.json.status === 'IN_STOCK' && Number(stockIn.json.quantityAfter) === 10,
    `Stock In failed: ${stockIn.status} ${stockIn.text}`);

  // 7. Stock Out -> LOW_STOCK (4 <= 5)
  const stockLow = await req('/stock-movements', {
    method: 'POST', token, branchId: mainBranch.id,
    body: { productId: prod.json.id, movementType: 'STOCK_OUT', quantity: 6, reference: `KIT-${runId}`, reason: 'Kitchen prep' },
  });
  assert(stockLow.status === 201 && stockLow.json.status === 'LOW_STOCK' && Number(stockLow.json.quantityAfter) === 4,
    `Stock Low failed: ${stockLow.status} ${stockLow.text}`);

  // 8. Stock Out -> OUT_OF_STOCK (0)
  const stockOut = await req('/stock-movements', {
    method: 'POST', token, branchId: mainBranch.id,
    body: { productId: prod.json.id, movementType: 'STOCK_OUT', quantity: 4, reference: `KIT-${runId}-2`, reason: 'Finished bottle' },
  });
  assert(stockOut.status === 201 && stockOut.json.status === 'OUT_OF_STOCK' && Number(stockOut.json.quantityAfter) === 0,
    `Stock Out-of-stock failed: ${stockOut.status} ${stockOut.text}`);
  console.log('6. Stock In -> Low Stock -> Out of Stock transitions OK');

  // 9. Wait briefly for outbox dispatcher (poll delay 5s) and verify Notification Service received alert
  let notifList = null;
  for (let i = 0; i < 10; i++) {
    notifList = await req('/api/notifications', { token });
    if (notifList.status === 200 && notifList.json?.items?.some(n => n.productName === `E2E Olive Oil ${runId}`)) {
      break;
    }
    await new Promise(r => setTimeout(r, 1000));
  }
  const alert = notifList?.json?.items?.find(n => n.productName === `E2E Olive Oil ${runId}`);
  assert(alert, `Expected notification for E2E Olive Oil ${runId}, got: ${notifList?.text}`);
  const readRes = await req(`/api/notifications/${alert.id}/read`, { method: 'PATCH', token });
  assert(readRes.status === 200, `Mark read failed: ${readRes.status}`);
  const resolveRes = await req(`/api/notifications/${alert.id}/resolve`, { method: 'PATCH', token });
  assert(resolveRes.status === 200, `Resolve failed: ${resolveRes.status}`);
  console.log('7. Outbox -> Notification Lambda -> Mark Read & Resolve OK');

  // 10. Dashboard & Reports
  const dash = await req('/dashboard/summary', { token, branchId: mainBranch.id });
  assert(dash.status === 200 && dash.json.outOfStockProducts >= 1, `Dashboard failed: ${dash.status}`);
  const rep = await req('/reports?days=30&bucket=day&deadStockDays=60', { token, branchId: mainBranch.id });
  assert(rep.status === 200 && rep.json.replenishment?.some(r => r.sku === `E2E-${runId}` && r.status === 'OUT_OF_STOCK'),
    `Reports failed: ${rep.status}`);
  console.log('8. Dashboard & Reports OK');

  console.log('ALL E2E CHECKS PASSED!');
}

main().catch(err => { console.error(err); process.exit(1); });
