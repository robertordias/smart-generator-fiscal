export const toLoginRequest = ({
  username,
  password
}) => ({
  username: username.trim(),
  password
});
export const toActiveCompanyRequest = issuerId => ({
  issuerId: issuerId || null
});
