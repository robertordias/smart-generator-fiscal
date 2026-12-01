/**
 * @typedef {Object} CreateCompanyRequest
 * @property {string} name
 * @property {string} cnpj
 * @property {string} municipality IBGE code, kept as text.
 *
 * @typedef {Object} RecipientRequest
 * @property {string} taxId
 * @property {string} name
 * @property {string|null} email
 * @property {{municipality:string,zip:string,street:string,number:string,neighborhood:string}|null} address
 *
 * @typedef {Object} ClientDraftRequest
 * @property {string} competence ISO calendar date.
 * @property {string} model Authorized model name, not editable fiscal parameters.
 * @property {number} settingsVersion
 * @property {string} recipientId
 * @property {string} amount Decimal string; do not round using binary floats.
 * @property {string} complement
 */
export {};
