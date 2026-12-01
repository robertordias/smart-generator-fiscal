/** Preserve decimal strings and idempotency in the transport contract. Never use float rounding here. */
export const toTransmitRequest = ({
  confirmIssuerTaxId
}) => ({
  confirmIssuerTaxId
});
export const toClientDraftRequest = ({
  competence,
  model,
  settingsVersion,
  recipientId,
  amount,
  complement
}) => ({
  competence,
  model,
  settingsVersion,
  recipientId,
  amount,
  complement
});
export function toPrepareNoteRequest(input) {
  const {
    draftId,
    recipient = null,
    serviceMunicipality = '',
    municipalServiceCode = '',
    nbs = ''
  } = input;
  const body = {
    draftId,
    recipient,
    serviceMunicipality,
    municipalServiceCode,
    nbs
  };
  for (const key of ['advancedDpsXml', 'federalTaxesXml', 'totalTaxesXml', 'ibsCbsXml']) {
    if (Object.hasOwn(input, key)) body[key] = input[key];
  }
  return body;
}
export function toDraftRequest(input) {
  const fields = ['issuerId', 'competence', 'variantName', 'amount', 'description', 'overrideReason', 'commercial'];
  return Object.fromEntries(fields.filter(key => Object.hasOwn(input, key)).map(key => [key, input[key]]));
}
