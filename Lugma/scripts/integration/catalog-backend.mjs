const baseUrl = (process.env.EXPO_PUBLIC_API_URL || 'http://127.0.0.1:8080').replace(/\/$/, '');
const headers = { Accept: 'application/json', 'Accept-Language': 'en' };

async function get(path) {
  const response = await fetch(`${baseUrl}${path}`, { headers });
  const payload = await response.json().catch(() => null);
  if (!response.ok || payload?.success !== true || !payload.data) throw new Error(`${path} failed: HTTP ${response.status}`);
  return payload.data;
}

const catalog = await get('/api/v1/public/brands/LUQMA/menu');
if (!Array.isArray(catalog.items) || !catalog.items.length) throw new Error('Luqma menu has no backend items');
const outletIds = new Set();
for (const item of catalog.items) {
  const detail = await get(`/api/v1/public/menu-items/${encodeURIComponent(item.id)}`);
  if (!Array.isArray(detail.prices) || !detail.prices.some(price => price.status === 'ACTIVE' && price.currency === 'SAR')) throw new Error(`No active SAR price for ${item.id}`);
  detail.prices.forEach(price => { if (price.outletId) outletIds.add(price.outletId); });
}
if (!outletIds.size) throw new Error('No server-derived outlet context in item prices');
console.log(`Luqma catalog contract passed: ${catalog.items.length} items, ${outletIds.size} outlet contexts`);
