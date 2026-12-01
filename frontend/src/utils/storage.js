export const DRAFT_RETENTION_MS = 24 * 60 * 60 * 1000;
// Keep existing keys so open forms survive the structural migration.
export const invoiceStoragePrefix = user => `sa-trindade:invoice:v1:${encodeURIComponent(user.tenantId)}:${encodeURIComponent(user.username)}:`;
export const clientIssueStorageKey = user => `fiscal:client-issue:v1:${user.tenantId}:${user.username}:${user.issuerId}`;
export function clearFiscalDrafts(storage) {
  try {
    const target = storage ?? globalThis.localStorage;
    for (const key of Object.keys(target)) {
      if (key.startsWith('sa-trindade:') || key.startsWith('nfse-') || key.startsWith('fiscal:client-issue:')) target.removeItem(key);
    }
    return true;
  } catch {
    return false;
  }
}
