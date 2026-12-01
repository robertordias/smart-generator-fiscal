/** Saved recipient data shared by the authorized providers in the office. */
export class Recipient {
  constructor(data) {
    Object.assign(this, data);
    this.values = Object.freeze({ ...data.values });
    Object.freeze(this);
  }
}
