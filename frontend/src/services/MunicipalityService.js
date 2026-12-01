import { BaseService } from './BaseService.js';
export class MunicipalityService extends BaseService {
  listQuery() {
    return this.resource('/municipalities');
  }
}
