/** A read-only query. Mutations must never be executed by resource-loading effects. */
export class ResourceQuery {
  constructor(key, execute) {
    this.key = key;
    this.execute = execute;
    Object.freeze(this);
  }
}
