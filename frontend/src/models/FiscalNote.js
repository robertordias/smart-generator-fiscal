export const terminalNoteStatuses = Object.freeze(['AUTHORIZED', 'REJECTED', 'CANCELLED']);
export class FiscalNote {
  constructor(data) {
    Object.assign(this, data);
    Object.freeze(this);
  }
  get isTerminal() {
    return terminalNoteStatuses.includes(this.status);
  }
  get isAuthorized() {
    return this.status === 'AUTHORIZED';
  }
  get canTransmit() {
    return this.status === 'PREPARED' || this.status === 'UNKNOWN' && this.retryAllowed === true;
  }
}
