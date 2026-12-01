import { BaseService } from './BaseService.js';
import { toSession } from '../dtos/responses/mappers.js';
import { toLoginRequest, toActiveCompanyRequest } from '../dtos/requests/authRequests.js';
export class AuthService extends BaseService {
  configuration(options) {
    return this.read('/auth/config', options);
  }
  session(options) {
    return this.read('/auth/session', options, toSession);
  }
  login(input) {
    return this.http('/auth/login', {
      method: 'POST',
      body: toLoginRequest(input)
    }).then(toSession);
  }
  logout() {
    return this.http('/auth/logout', {
      method: 'POST'
    });
  }
  selectCompany(id) {
    return this.http('/auth/company', {
      method: 'POST',
      body: toActiveCompanyRequest(id)
    }).then(toSession);
  }
}
