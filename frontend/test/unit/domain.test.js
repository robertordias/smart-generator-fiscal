import test from 'node:test';
import assert from 'node:assert/strict';
import { quote, defaultTaxes, subtotal, decimal } from '../../src/domain/invoiceCalculations.js';
import { FiscalNote } from '../../src/models/FiscalNote.js';
import { Session } from '../../src/models/Session.js';
import { Company } from '../../src/models/Company.js';
import { invoiceStoragePrefix, clientIssueStorageKey, clearFiscalDrafts } from '../../src/utils/storage.js';

test('financial calculation preserves cents at large values and fractional quantities', () => {
  assert.equal(decimal(subtotal({ quantity: '1.2500', unitPrice: '7.96' })), '9.95');
  const result = quote([{ quantity: '1', unitPrice: '999999999999.99' }], '0.00', '0.00', defaultTaxes());
  assert.equal(result.gross, '999999999999.99');
  assert.equal(result.net, '999999999999.99');
});

test('retentions and unconditional discounts use the established integer rounding', () => {
  const taxes = defaultTaxes({ issWithheld: true, issRate: '2.01' }, '7.96');
  const result = quote([{ quantity: '1', unitPrice: '7.96' }], '0', '0', taxes);
  assert.equal(result.taxes.iss, '0.16');
  assert.equal(result.net, '7.80');
  assert.equal(taxes.iss.rate, '2.01');
});

test('uncertain fiscal result stays pending and cannot be retried without server permission', () => {
  const pending = new FiscalNote({ id: 'note', status: 'UNKNOWN', retryAllowed: false });
  assert.equal(pending.isTerminal, false);
  assert.equal(pending.canTransmit, false);
  assert.equal(new FiscalNote({ status: 'UNKNOWN', retryAllowed: true }).canTransmit, true);
  assert.equal(new FiscalNote({ status: 'AUTHORIZED' }).isTerminal, true);
  assert.throws(() => { pending.status = 'AUTHORIZED'; }, TypeError);
});

test('session expiration uses its absolute deadline', () => {
  const session = new Session({ user: { role: 'CLIENTE' }, expiresAt: '2026-12-01T20:00:00Z', csrfToken: 'csrf' });
  assert.equal(session.isExpired(Date.parse('2026-12-01T19:59:59Z')), false);
  assert.equal(session.isExpired(Date.parse('2026-12-01T20:00:00Z')), true);
});

test('company search accepts formatted CNPJ and case-insensitive company name', () => {
  const company = new Company({ name: 'Empresa Exemplo', cnpj: '11222333000181' });
  assert.equal(company.matches('EXEMPLO'), true);
  assert.equal(company.matches('11.222.333/0001-81'), true);
  assert.equal(company.matches('ausente'), false);
});

test('draft keys preserve compatibility and distinguish user, tenant and company', () => {
  const user = { username: 'client@example.test', tenantId: 'tenant', issuerId: 'company' };
  assert.notEqual(invoiceStoragePrefix(user), invoiceStoragePrefix({ ...user, tenantId: 'other' }));
  assert.notEqual(clientIssueStorageKey(user), clientIssueStorageKey({ ...user, issuerId: 'other' }));
  assert.match(invoiceStoragePrefix(user), /^sa-trindade:invoice:v1:/);
});

test('logout cleanup removes fiscal drafts and preserves unrelated browser data', () => {
  const removed = [];
  const storage = { 'fiscal:client-issue:v1:test': 'data', 'sa-trindade:invoice:v1:test': 'data', unrelated: 'keep', removeItem: key => removed.push(key) };
  assert.equal(clearFiscalDrafts(storage), true);
  assert.deepEqual(removed.sort(), ['fiscal:client-issue:v1:test', 'sa-trindade:invoice:v1:test']);
  assert.equal(clearFiscalDrafts({ 'sa-trindade:test': 'data', removeItem() { throw new Error('Unavailable'); } }), false);
});
