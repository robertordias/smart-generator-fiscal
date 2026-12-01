import { BaseService, segment, withQuery } from './BaseService.js';
import { toFiscalNote, toNotePage } from '../dtos/responses/mappers.js';
import { toTransmitRequest, toPrepareNoteRequest } from '../dtos/requests/invoiceRequests.js';
const root = id => `/nfse/notes/${segment(id)}`;
export class NfseService extends BaseService {
  configQuery() {
    return this.resource('/nfse/config');
  }
  listQuery(filters) {
    return this.resource(withQuery('/nfse/notes', filters), toNotePage);
  }
  historyQuery(id) {
    return this.resource(`${root(id)}/history`);
  }
  sharingQuery(id) {
    return this.resource(`${root(id)}/sharing`);
  }
  get(id, options) {
    return this.read(root(id), options, toFiscalNote);
  }
  prepare(body) {
    return this.http('/nfse/prepare', {
      method: 'POST',
      body: toPrepareNoteRequest(body)
    }).then(toFiscalNote);
  }
  transmit(id, body) {
    return this.execute(id, 'transmit', toTransmitRequest(body));
  }
  query(id) {
    return this.execute(id, 'query');
  }
  execute(id, operation, body) {
    if (!['transmit', 'query', 'cancel', 'retry-cancel'].includes(operation)) throw new Error('Operação fiscal inválida.');
    // Deliberately no automatic mutation retry, including network failures.
    return this.http(`${root(id)}/${operation}`, {
      method: 'POST',
      ...(body ? {
        body
      } : {})
    }).then(toFiscalNote);
  }
  file(id, kind) {
    if (!['xml', 'dps', 'event'].includes(kind)) throw new Error('Tipo de documento inválido.');
    return this.http(`${root(id)}/files/${kind}`, {
      responseType: 'blob'
    });
  }
}
