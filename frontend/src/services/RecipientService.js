import { toRecipient, toRecipients } from '../dtos/responses/mappers.js';
import { BaseService, segment } from './BaseService.js';
import { toRecipientRequest } from '../dtos/requests/recipientRequests.js';
const root = id => `/issuers/${segment(id)}/recipients`;
export class RecipientService extends BaseService {
  listQuery(id) {
    return this.resource(root(id), toRecipients);
  }
  catalogQuery() {
    return this.resource('/recipients', toRecipients);
  }
  lookup(id, taxId) {
    return this.read(`${root(id)}/cnpj/${segment(taxId)}`);
  }
  save(id, recipientId, body) {
    return this.http(`${root(id)}${recipientId ? `/${segment(recipientId)}` : ''}`, {
      method: recipientId ? 'PUT' : 'POST',
      body: toRecipientRequest(body)
    }).then(toRecipient);
  }
  link(id, body) {
    return this.http(`/recipients/${segment(id)}/issuers`, {
      method: 'POST',
      body
    });
  }
}
