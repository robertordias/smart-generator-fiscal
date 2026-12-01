import { toDraftRequest } from '../dtos/requests/invoiceRequests.js';
import { BaseService, segment, withQuery } from './BaseService.js';
export class DraftService extends BaseService {
  listQuery(filters) {
    return this.resource(withQuery('/drafts', filters));
  }
  getQuery(id) {
    return this.resource(`/drafts/${segment(id)}`);
  }
  get(id, options) {
    return this.read(`/drafts/${segment(id)}`, options);
  }
  create(body, key) {
    return this.http('/drafts', {
      method: 'POST',
      headers: {
        'Idempotency-Key': key
      },
      body: toDraftRequest(body)
    });
  }
}
