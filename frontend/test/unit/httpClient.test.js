import test from 'node:test';
import assert from 'node:assert/strict';
import { createHttpClient } from '../../src/services/httpClient.js';
import { ApiError } from '../../src/models/ApiError.js';

const originalFetch = globalThis.fetch;

test('HTTP client sends cookie and CSRF, never Authorization bearer', async () => {
  let options;
  globalThis.fetch = async (url, input) => { assert.equal(url, '/api/drafts'); options = input; return Response.json({ id: 'draft' }); };
  try {
    await createHttpClient('csrf')('/drafts', { method: 'POST', body: { amount: '7.96' }, headers: { 'Idempotency-Key': 'operation' } });
    assert.equal(options.credentials, 'same-origin');
    assert.equal(options.cache, 'no-store');
    assert.equal(options.headers['X-CSRF-Token'], 'csrf');
    assert.equal(options.headers['Idempotency-Key'], 'operation');
    assert.equal(options.headers.Authorization, undefined);
    assert.equal(JSON.parse(options.body).amount, '7.96');
  } finally { globalThis.fetch = originalFetch; }
});

test('unauthorized callback fires only for 401 and field errors are retained', async () => {
  let expired = 0;
  const request = createHttpClient('csrf', () => expired++);
  try {
    globalThis.fetch = async () => Response.json({ error: 'Revise', fields: { nbs: 'Inválido' } }, { status: 403 });
    await assert.rejects(request('/example'), error => error instanceof ApiError && error.status === 403 && error.fields.nbs === 'Inválido');
    assert.equal(expired, 0);
    globalThis.fetch = async () => Response.json({ error: 'Expirada' }, { status: 401 });
    await assert.rejects(request('/example'), error => error.status === 401);
    assert.equal(expired, 1);
  } finally { globalThis.fetch = originalFetch; }
});

test('aborted request remains an AbortError and is not converted to a network failure', async () => {
  const aborted = new DOMException('Cancelled', 'AbortError');
  globalThis.fetch = async () => { throw aborted; };
  try { await assert.rejects(createHttpClient()('/example'), error => error === aborted); }
  finally { globalThis.fetch = originalFetch; }
});

test('multipart uploads leave content type to the browser', async () => {
  let options;
  globalThis.fetch = async (_, input) => { options = input; return Response.json({}); };
  try {
    const body = new FormData(); body.append('corrections', '{}');
    await createHttpClient('csrf')('/issuers/import', { method: 'POST', body });
    assert.equal(options.headers['Content-Type'], undefined);
    assert.equal(options.body, body);
  } finally { globalThis.fetch = originalFetch; }
});
