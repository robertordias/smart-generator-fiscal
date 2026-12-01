import { BaseService, withQuery } from './BaseService.js';
export class OfficeService extends BaseService {
  dashboardQuery(filters) {
    return this.resource(withQuery('/office/dashboard', filters));
  }
  summaryQuery(filters) {
    return this.resource(withQuery('/dashboard', filters));
  }
  xmlSummaryQuery(filters) {
    return this.resource(withQuery('/office/xml/summary', filters));
  }
  exportXml(filters) {
    return this.http(withQuery('/office/xml/export', filters), {
      responseType: 'blob'
    });
  }
}
