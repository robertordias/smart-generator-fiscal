import { downloadBlob } from "../utils/download.js";
import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useAuth, useResource, useWorkspace } from "../contexts/index.js";
export function useNotesController() {
  const {
    services: backend
  } = useAuth();
  const {
    issuerId,
    companies,
    isManager,
    can
  } = useWorkspace();
  const [params, setParams] = useSearchParams();
  const [prepare, setPrepare] = useState(!!params.get('draft'));
  const [filters, setFilters] = useState({
    status: params.get('status') || '',
    environment: '',
    from: '',
    to: '',
    search: ''
  });
  const [sharing, setSharing] = useState(null);
  function filter(key, value) {
    setFilters(current => ({
      ...current,
      [key]: value
    }));
    setPage(0);
  }
  const [page, setPage] = useState(0);
  const [selected, setSelected] = useState(null);
  const [confirm, setConfirm] = useState(null);
  const [typed, setTyped] = useState('');
  const [reasonCode, setReasonCode] = useState('1');
  const [reason, setReason] = useState('');
  const [busy, setBusy] = useState('');
  const [error, setError] = useState(null);
  const notes = useResource(backend.nfse.listQuery({
    issuerId,
    page,
    size: 10,
    ...filters
  }));
  const config = useResource(backend.nfse.configQuery());
  useEffect(() => {
    if (params.get('draft')) setPrepare(true);
  }, [params]);
  useEffect(() => {
    const id = params.get('note');
    if (!id) return;
    const controller = new AbortController();
    backend.nfse.get(id, {
      signal: controller.signal
    }).then(setSelected).catch(e => {
      if (e.name !== 'AbortError') setError(e);
    });
    return () => controller.abort();
  }, [params, backend]);
  const company = id => companies.data?.find(c => c.id === id);
  function closePrepare() {
    setPrepare(false);
    setParams({}, {
      replace: true
    });
  }
  async function mutate(note, operation, body) {
    setBusy(note.id);
    setError(null);
    try {
      const result = await backend.nfse.execute(note.id, operation, body);
      setSelected(result);
      setConfirm(null);
      notes.reload();
    } catch (e) {
      setError(e);
    } finally {
      setBusy('');
    }
  }
  function ask(note, operation) {
    setTyped('');
    setReason('');
    setReasonCode('1');
    setConfirm({
      note,
      operation
    });
  }
  return {
    isManager,
    can,
    params,
    setParams,
    prepare,
    setPrepare,
    filters,
    setFilters,
    sharing,
    setSharing,
    filter,
    page,
    setPage,
    selected,
    setSelected,
    confirm,
    setConfirm,
    typed,
    setTyped,
    reasonCode,
    setReasonCode,
    reason,
    setReason,
    busy,
    error,
    notes,
    config,
    company,
    closePrepare,
    mutate,
    ask
  };
}
export function useNoteDetailsController({
  note,
  company,
  onClose,
  onQuery,
  onTransmit,
  onCancel,
  onRetryCancel,
  onReview,
  busy
}) {
  const {
    services: backend
  } = useAuth();
  const {
    isManager,
    can
  } = useWorkspace();
  const history = useResource(can('audit:read') ? backend.nfse.historyQuery(note.id) : null);
  const [error, setError] = useState(null);
  async function download(kind) {
    try {
      const blob = await backend.nfse.file(note.id, kind);
      downloadBlob(blob, `${kind}-${note.id}.xml`);
    } catch (e) {
      setError(e);
    }
  }
  return {
    isManager,
    can,
    history,
    error,
    download
  };
}
