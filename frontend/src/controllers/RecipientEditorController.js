import { useState } from 'react';
import { useAuth } from "../contexts/index.js";
import { blankAddress } from "../models/forms/RecipientEditorState.js";
export function useRecipientEditorController({
  issuerId,
  initial,
  onClose,
  onSaved
}) {
  const {
    services: backend
  } = useAuth();
  const [form, setForm] = useState(() => ({
    taxId: '',
    name: '',
    email: '',
    address: null,
    ...initial?.values
  }));
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const [lookupNotice, setLookupNotice] = useState('');
  const change = (key, value) => setForm(f => ({
    ...f,
    [key]: value
  }));
  async function lookup() {
    setBusy(true);
    setError(null);
    setLookupNotice('');
    try {
      const result = await backend.recipients.lookup(issuerId, form.taxId);
      setForm(current => ({
        ...current,
        name: result.name || current.name,
        email: current.email || result.email || '',
        address: {
          ...blankAddress(),
          ...result.address
        }
      }));
      setLookupNotice('Dados preenchidos pela BrasilAPI. Confira o endereço e clique em Salvar tomador. A consulta não grava alterações automaticamente.');
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  }
  async function save(event) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      const saved = await backend.recipients.save(issuerId, initial?.id, {
        ...form,
        name: form.name.trim(),
        email: form.email?.trim() || null
      });
      onSaved(saved);
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  }
  return {
    form,
    busy,
    error,
    lookupNotice,
    change,
    lookup,
    save
  };
}
