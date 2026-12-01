import { clientIssueStorageKey, DRAFT_RETENTION_MS } from '../utils/storage.js';
import { downloadBlob } from "../utils/download.js";
import { useEffect, useState } from 'react';
import { useAuth, useResource } from "../contexts/index.js";
import { today } from "../utils/formatters.js";
import { empty } from "../models/forms/ClientIssueState.js";
export function useIssueController({
  user
}) {
  const {
    services: backend
  } = useAuth();
  const storageKey = clientIssueStorageKey(user);
  const [form, setForm] = useState(() => {
    try {
      const saved = JSON.parse(localStorage.getItem(storageKey));
      if (saved?.version === 1 && saved.form && (!saved.updatedAt || Date.now() - Date.parse(saved.updatedAt) > DRAFT_RETENTION_MS)) {
        const minimal = {
          ...empty(),
          noteId: saved.form.noteId || '',
          draftId: saved.form.draftId || ''
        };
        localStorage.setItem(storageKey, JSON.stringify({
          version: 1,
          updatedAt: new Date().toISOString(),
          form: minimal
        }));
        return minimal;
      }
      if (saved?.version === 1 && saved.form && typeof saved.form.competence === 'string') return {
        ...empty(),
        ...Object.fromEntries(Object.entries(saved.form).filter(([k, v]) => Object.hasOwn(empty(), k) && typeof v === 'string'))
      };
    } catch {/* Start a clean form if unavailable. */}
    return empty();
  });
  const [storageError, setStorageError] = useState(false);
  function commit(next) {
    setForm(next);
    try {
      localStorage.setItem(storageKey, JSON.stringify({
        version: 1,
        updatedAt: new Date().toISOString(),
        form: next
      }));
      setStorageError(false);
    } catch {
      setStorageError(true);
    }
  }
  function field(key, value) {
    commit({
      ...form,
      [key]: value,
      draftId: '',
      key: '',
      signature: ''
    });
    setDraft(null);
  }
  const setup = useResource(backend.clientEmission.setupQuery(form.competence || today()));
  const recipients = useResource(user.issuerId ? backend.recipients.listQuery(user.issuerId) : null);
  const [editor, setEditor] = useState(false);
  const [draft, setDraft] = useState(null);
  const [note, setNote] = useState(null);
  const [review, setReview] = useState(false);
  const [sharing, setSharing] = useState(false);
  const [busy, setBusy] = useState('');
  const [error, setError] = useState(null);
  useEffect(() => {
    if (!form.noteId || note?.id === form.noteId) return;
    const controller = new AbortController();
    backend.nfse.get(form.noteId, {
      signal: controller.signal
    }).then(setNote).catch(e => {
      if (e.name !== 'AbortError') setError(e);
    });
    return () => controller.abort();
  }, [backend, form.noteId, note?.id]);
  useEffect(() => {
    if (!form.draftId || form.noteId || draft?.id === form.draftId) return;
    const controller = new AbortController();
    backend.clientEmission.getDraft(form.draftId, {
      signal: controller.signal
    }).then(result => {
      setDraft(result);
      setReview(true);
    }).catch(e => {
      if (e.name !== 'AbortError') setError(e);
    });
    return () => controller.abort();
  }, [backend, form.draftId, form.noteId, draft?.id]);
  async function prepareReview(event) {
    event.preventDefault();
    setBusy('review');
    setError(null);
    const body = {
      competence: form.competence,
      model: form.model,
      settingsVersion: setup.data?.version,
      recipientId: form.recipientId,
      amount: form.amount,
      complement: form.complement
    };
    const signature = JSON.stringify(body);
    const key = form.signature === signature && form.key ? form.key : crypto.randomUUID();
    const pending = {
      ...form,
      key,
      signature
    };
    commit(pending);
    try {
      const result = await backend.clientEmission.createDraft(body, key);
      setDraft(result);
      commit({
        ...pending,
        draftId: result.id
      });
      setReview(true);
    } catch (e) {
      setError(e);
    } finally {
      setBusy('');
    }
  }
  async function issue() {
    setBusy('issue');
    setError(null);
    try {
      const prepared = note || (await backend.clientEmission.prepare(draft.id));
      setNote(prepared);
      commit({
        ...form,
        noteId: prepared.id
      });
      setReview(false);
      const result = await backend.nfse.transmit(prepared.id, {
        confirmIssuerTaxId: setup.data.issuer.cnpj
      });
      setNote(result);
      if (result.status === 'AUTHORIZED' || result.status === 'CANCELLED') commit({
        ...empty(),
        noteId: result.id
      });
    } catch (e) {
      setError(e);
    } finally {
      setBusy('');
    }
  }
  async function query() {
    setBusy('query');
    setError(null);
    try {
      const result = await backend.nfse.query(note.id);
      setNote(result);
      if (['AUTHORIZED', 'CANCELLED'].includes(result.status)) commit({
        ...empty(),
        noteId: result.id
      });
    } catch (e) {
      setError(e);
    } finally {
      setBusy('');
    }
  }
  async function download() {
    setBusy('download');
    setError(null);
    try {
      const blob = await backend.nfse.file(note.id, "xml");
      downloadBlob(blob, `nfse-${note.officialNumber}.xml`);
    } catch (e) {
      setError(e);
    } finally {
      setBusy('');
    }
  }
  function restart() {
    setNote(null);
    setDraft(null);
    setReview(false);
    setError(null);
    commit({
      ...form,
      draftId: '',
      noteId: '',
      key: '',
      signature: ''
    });
  }
  const selected = setup.data?.models.find(m => m.name === form.model);
  async function recoverNote() {
    setBusy('recover');
    setError(null);
    try {
      setNote(await backend.nfse.get(form.noteId));
    } catch (e) {
      setError(e);
    } finally {
      setBusy('');
    }
  }
  return {
    form,
    storageError,
    field,
    setup,
    recipients,
    editor,
    setEditor,
    draft,
    note,
    review,
    setReview,
    sharing,
    setSharing,
    busy,
    error,
    prepareReview,
    issue,
    query,
    download,
    restart,
    selected,
    recoverNote
  };
}
