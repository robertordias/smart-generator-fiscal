/** @param {import("./contracts.js").RecipientRequest} input */
export const toRecipientRequest = ({
  taxId,
  name,
  email,
  address
}) => ({
  taxId,
  name: name.trim(),
  email: email?.trim() || null,
  address
});
