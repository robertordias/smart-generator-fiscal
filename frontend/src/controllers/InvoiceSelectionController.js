import { useEffect } from 'react';
import { useAuth, useWorkspace } from "../contexts/index.js";
import { invoiceStoragePrefix } from "../utils/storage.js";
export function useInvoiceSelectionController() {
  const {
    user
  } = useAuth();
  const {
    issuerId,
    setIssuerId,
    companies
  } = useWorkspace();
  const prefix = invoiceStoragePrefix(user);
  useEffect(() => {
    if (issuerId) {
      try {
        localStorage.setItem(`${prefix}lastIssuer`, issuerId);
      } catch {/* Form displays storage failures. */}
    } else if (companies.data?.length) {
      try {
        const last = localStorage.getItem(`${prefix}lastIssuer`);
        if (companies.data.some(c => c.id === last)) setIssuerId(last);
      } catch {/* Optional selection hint. */}
    }
  }, [issuerId, companies.data, prefix]);
  return {
    issuerId,
    prefix
  };
}
