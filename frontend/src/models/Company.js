import { cnpj } from '../utils/formatters.js';
export class Company {
  constructor(data) {
    Object.assign(this, data);
    Object.freeze(this);
  }
  matches(search = '') {
    return `${this.name} ${this.cnpj} ${cnpj(this.cnpj)}`.toLocaleLowerCase('pt-BR').includes(search.toLocaleLowerCase('pt-BR'));
  }
}
