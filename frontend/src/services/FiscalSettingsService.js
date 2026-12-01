import { toFiscalDefaultsRequest } from '../dtos/requests/fiscalRequests.js';
import { BaseService, segment, withQuery } from './BaseService.js';
export class FiscalSettingsService extends BaseService {
  servicesQuery(id, filters) {
    return this.resource(withQuery(`/issuers/${segment(id)}/services`, filters));
  }
  defaultsQuery(id, filters) {
    return this.resource(withQuery(`/issuers/${segment(id)}/defaults`, filters));
  }
  save(id, existing, body) {
    const path = `/issuers/${segment(id)}/defaults`;
    return this.http(existing ? withQuery(`${path}/${segment(existing.id)}`, {
      version: existing.version
    }) : path, {
      method: existing ? 'PUT' : 'POST',
      body: toFiscalDefaultsRequest(body)
    });
  }
}
