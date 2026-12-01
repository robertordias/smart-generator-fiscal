import { BaseService, segment } from './BaseService.js';
import { toCompany, toCompanies } from '../dtos/responses/mappers.js';
import { toCreateCompanyRequest } from '../dtos/requests/companyRequests.js';
const registration = id => `/issuers/${segment(id)}/registration`;
export class CompanyService extends BaseService {
  listQuery() {
    return this.resource('/issuers', toCompanies);
  }
  registrationQuery(id) {
    return this.resource(registration(id));
  }
  getRegistration(id) {
    return this.read(registration(id));
  }
  create(input) {
    return this.http('/issuers', {
      method: 'POST',
      body: toCreateCompanyRequest(input)
    }).then(toCompany);
  }
  previewImport(body) {
    return this.http('/issuers/import/preview', {
      method: 'POST',
      body
    });
  }
  importCompanies(body) {
    return this.http('/issuers/import', {
      method: 'POST',
      body
    });
  }
}
