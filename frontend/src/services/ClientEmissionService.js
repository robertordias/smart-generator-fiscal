import { BaseService, segment, withQuery } from './BaseService.js';
import { toClientDraftRequest } from '../dtos/requests/invoiceRequests.js';
import { toFiscalNote } from '../dtos/responses/mappers.js';
export class ClientEmissionService extends BaseService {
  setupQuery(competence) {
    return this.resource(withQuery('/client/setup', {
      competence
    }));
  }
  getDraft(id, options) {
    return this.read(`/client/drafts/${segment(id)}`, options);
  }
  createDraft(body, key) {
    return this.http('/client/drafts', {
      method: 'POST',
      headers: {
        'Idempotency-Key': key
      },
      body: toClientDraftRequest(body)
    });
  }
  prepare(id) {
    return this.http(`/client/drafts/${segment(id)}/prepare`, {
      method: 'POST'
    }).then(toFiscalNote);
  }
}
