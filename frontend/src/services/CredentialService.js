import { BaseService, segment } from './BaseService.js';
const issuer = (id, kind) => `/nfse/issuers/${segment(id)}/${kind}`;
export class CredentialService extends BaseService {
  certificatesQuery() {
    return this.resource('/nfse/certificates');
  }
  profileQuery(id) {
    return this.resource(issuer(id, 'profile'));
  }
  proxyQuery(id) {
    return this.resource(issuer(id, 'proxy'));
  }
  importCertificate(body) {
    return this.http('/nfse/certificates', {
      method: 'POST',
      body
    });
  }
  saveIssuer(id, kind, body) {
    if (!['profile', 'proxy'].includes(kind)) throw new Error('Configuração fiscal inválida.');
    return this.http(issuer(id, kind), {
      method: 'PUT',
      body
    });
  }
  revoke(id) {
    return this.http(`/nfse/certificates/${segment(id)}`, {
      method: 'DELETE'
    });
  }
}
