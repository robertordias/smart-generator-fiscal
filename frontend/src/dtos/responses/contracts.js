/**
 * @typedef {Object} UserResponse
 * @property {string} username
 * @property {string} name
 * @property {string} tenantId
 * @property {string|null} issuerId
 * @property {string[]} permissions
 * @property {string[]} companyIds
 * @property {boolean} allCompanies
 *
 * @typedef {Object} SessionResponse
 * @property {UserResponse} user
 * @property {string} expiresAt Absolute deadline supplied by the server.
 * @property {string} csrfToken CSRF protection, not an OAuth access token.
 *
 * @typedef {Object} NoteResponse
 * @property {string} id
 * @property {string} issuerId
 * @property {string} draftId
 * @property {string} status Fiscal result confirmed by the backend.
 * @property {string|number} amount
 * @property {string} competence
 * @property {boolean} retryAllowed Explicit permission to resend the same operation.
 */
export {};
