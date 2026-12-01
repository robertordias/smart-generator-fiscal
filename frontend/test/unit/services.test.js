import test from 'node:test';
import assert from 'node:assert/strict';
import { createServices } from '../../src/services/createServices.js';
import { toPrepareNoteRequest } from '../../src/dtos/requests/invoiceRequests.js';
import { toCompanyImportRequest } from '../../src/dtos/requests/companyRequests.js';
import { toSession } from '../../src/dtos/responses/mappers.js';

function transport(result = {}) {
  const calls = [];
  const http = async (...args) => { calls.push(args); return result; };
  return { calls, services: createServices(http) };
}

test('draft contract preserves decimal precision and the caller idempotency key', async () => {
  const { calls, services } = transport();
  await services.drafts.create({ issuerId: 'company', competence: '2026-12-01', amount: '999999999999.99', commercial: { items: [{ quantity: '0.0001', unitPrice: '0.01' }] }, tenantId: 'forged', status: 'AUTHORIZED' }, 'same-operation');
  const [path, options] = calls[0];
  assert.equal(path, '/drafts');
  assert.equal(options.headers['Idempotency-Key'], 'same-operation');
  assert.equal(options.body.amount, '999999999999.99');
  assert.equal(options.body.commercial.items[0].quantity, '0.0001');
  assert.equal(Object.hasOwn(options.body, 'tenantId'), false);
  assert.equal(Object.hasOwn(options.body, 'status'), false);
});

test('fiscal POST failures are propagated without retrying the operation', async () => {
  let count = 0;
  const failure = new Error('Synthetic network failure');
  const services = createServices(async () => { count++; throw failure; });
  await assert.rejects(services.nfse.transmit('note', { confirmIssuerTaxId: '123', actor: 'forged' }), error => error === failure);
  assert.equal(count, 1);
});

test('invalid fiscal operations are rejected before transport', () => {
  const { calls, services } = transport();
  assert.throws(() => services.nfse.execute('note', '../certificates', {}));
  assert.throws(() => services.nfse.file('note', '../../private-key'));
  assert.throws(() => services.credentials.saveIssuer('issuer', 'unknown', {}));
  assert.equal(calls.length, 0);
});

test('query keys are stable and filters retain zero while omitting empty values', async () => {
  const { calls, services } = transport({ items: [] });
  const first = services.nfse.listQuery({ page: 0, size: 10, search: 'São Paulo & clientes', issuerId: '' });
  const second = services.nfse.listQuery({ page: 0, size: 10, search: 'São Paulo & clientes', issuerId: '' });
  assert.equal(first.key, second.key);
  assert.match(first.key, /page=0/);
  assert.doesNotMatch(first.key, /issuerId/);
  const controller = new AbortController();
  await first.execute({ signal: controller.signal });
  assert.equal(calls[0][1].signal, controller.signal);
});

test('identifiers are encoded as path segments', async () => {
  const { calls, services } = transport({ id: 'example', status: 'UNKNOWN' });
  await services.nfse.get('a/b?x=1');
  assert.equal(calls[0][0], '/nfse/notes/a%2Fb%3Fx%3D1');
});

test('fiscal defaults edit preserves version, NBS and valid decimal strings', async () => {
  const { calls, services } = transport();
  await services.fiscalSettings.save('issuer', { id: 'profile', version: 4 }, { nbs: '109102000', issRate: '2.0100', role: 'ADMIN' });
  assert.equal(calls[0][0], '/issuers/issuer/defaults/profile?version=4');
  assert.equal(calls[0][1].method, 'PUT');
  assert.deepEqual(calls[0][1].body, { issRate: '2.0100', nbs: '109102000' });
});

test('preparation preserves all supported advanced XML fields', () => {
  const dto = toPrepareNoteRequest({ draftId: 'draft', advancedDpsXml: '<DPS/>', federalTaxesXml: '<tribFed/>', totalTaxesXml: '<totTrib/>', ibsCbsXml: '<IBSCBS/>', status: 'AUTHORIZED' });
  assert.equal(dto.advancedDpsXml, '<DPS/>');
  assert.equal(dto.federalTaxesXml, '<tribFed/>');
  assert.equal(dto.totalTaxesXml, '<totTrib/>');
  assert.equal(dto.ibsCbsXml, '<IBSCBS/>');
  assert.equal(Object.hasOwn(dto, 'status'), false);
});

test('client draft request cannot add fiscal settings to the protected model contract', async () => {
  const { calls, services } = transport();
  await services.clientEmission.createDraft({ model: 'Padrão', settingsVersion: 2, amount: '7.96', recipientId: 'recipient', competence: '2026-12-01', complement: '', issRate: '99' }, 'operation');
  assert.equal(calls[0][1].body.model, 'Padrão');
  assert.equal(Object.hasOwn(calls[0][1].body, 'issRate'), false);
  assert.equal(calls[0][1].headers['Idempotency-Key'], 'operation');
});

test('import builds multipart with the corrections contract', () => {
  const form = toCompanyImportRequest(new Blob(['CSV'], { type: 'text/csv' }), { 2: { cnpj: 'corrected' } });
  assert.equal(form.get('file').size, 3);
  assert.deepEqual(JSON.parse(form.get('corrections')), { 2: { cnpj: 'corrected' } });
});

test('session mapping exposes no OAuth tokens and invalid dates expire closed', () => {
  const session = toSession({ user: { username: 'demo', role: 'GESTOR', permissions: ['fiscal:read'], access_token: 'DO_NOT_EXPOSE' }, expiresAt: 'invalid', csrfToken: 'csrf', refresh_token: 'DO_NOT_EXPOSE' });
  assert.equal(JSON.stringify(session).includes('DO_NOT_EXPOSE'), false);
  assert.equal(session.isExpired(), true);
  assert.equal(session.user.can('fiscal:read'), true);
  assert.equal(session.user.can('fiscal:issue'), false);
});

test('recipient response mapping keeps the saved address and separates the editable values object', async () => {
  const address = { municipality: '3550308', zip: '01001000', street: 'Rua de teste', number: '1', neighborhood: 'Centro' };
  const response = { id: 'recipient', values: { taxId: '11222333000181', name: 'Exemplo', email: 'demo@example.test', address } };
  const { services } = transport([response]);
  const [recipient] = await services.recipients.listQuery('issuer').execute({});
  assert.deepEqual(recipient.values.address, address);
  assert.notEqual(recipient.values, response.values);
  assert.throws(() => { recipient.values.name = 'Alterado'; }, TypeError);
});
