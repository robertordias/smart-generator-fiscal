/** @param {import("./contracts.js").CreateCompanyRequest} input */
export const toCreateCompanyRequest = ({
  name,
  cnpj,
  municipality
}) => ({
  name: name.trim(),
  cnpj,
  municipality
});
export function toCompanyImportRequest(file, corrections = {}) {
  const body = new FormData();
  body.append('file', file);
  body.append('corrections', JSON.stringify(corrections));
  return body;
}
