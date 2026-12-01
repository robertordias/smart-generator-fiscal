import { useState } from 'react';
import { useAuth, useResource, useWorkspace } from "../contexts/index.js";
export function useRecipientLinksController({
  initialId = '',
  onClose,
  onSaved
}) {
  const {
    services: backend
  } = useAuth();
  const {
    companies
  } = useWorkspace();
  const catalog = useResource(backend.recipients.catalogQuery());
  const [recipientId, setRecipientId] = useState(initialId);
  const [selected, setSelected] = useState([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const recipient = catalog.data?.find(row => row.id === recipientId);
  async function save(event) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await backend.recipients.link(recipientId, {
        issuerIds: selected
      });
      onSaved();
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  }
  return {
    companies,
    catalog,
    recipientId,
    setRecipientId,
    selected,
    setSelected,
    busy,
    error,
    recipient,
    save
  };
}
