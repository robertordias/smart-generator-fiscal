import { User } from './User.js';
export class Session {
  constructor(data) {
    this.user = new User(data.user);
    this.expiresAt = data.expiresAt;
    this.csrfToken = data.csrfToken;
    Object.freeze(this);
  }
  isExpired(now = Date.now()) {
    const expires = Date.parse(this.expiresAt);
    return !Number.isFinite(expires) || now >= expires;
  }
}
