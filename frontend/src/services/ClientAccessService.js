import { BaseService, segment } from './BaseService.js';
const root = id => `/issuers/${segment(id)}/client-access`;
export class ClientAccessService extends BaseService {
  linkQuery(id) {
    return this.resource(`${root(id)}/link`);
  }
  settingsQuery(id) {
    return this.resource(root(id));
  }
  usersQuery(id) {
    return this.resource(`${root(id)}/users`);
  }
  save(id, body) {
    return this.http(root(id), {
      method: 'PUT',
      body
    });
  }
  createUser(id, body) {
    return this.http(`${root(id)}/users`, {
      method: 'POST',
      body
    });
  }
}
