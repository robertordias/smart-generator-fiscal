import { ResourceQuery } from '../models/ResourceQuery.js';
import { query } from '../utils/formatters.js';
export const segment = value => encodeURIComponent(String(value));
export const withQuery = (path, filters = {}) => `${path}${query(filters) ? `?${query(filters)}` : ''}`;
export class BaseService {
  constructor(http) {
    this.http = http;
  }
  read(path, options, map = value => value) {
    return this.http(path, options).then(map);
  }
  resource(path, map) {
    return new ResourceQuery(path, options => this.read(path, options, map));
  }
}
