import { downloadBlob } from "../utils/download.js";
import { useState } from 'react';
import { useAuth, useResource, useWorkspace } from "../contexts/index.js";
import { today } from "../utils/formatters.js";
export function useAccountingController() {
  const {
    services: backend
  } = useAuth();
  const {
    issuerId,
    setIssuerId,
    companies,
    isManager
  } = useWorkspace();
  const [from, setFrom] = useState(`${today().slice(0, 7)}-01`);
  const [to, setTo] = useState(today());
  const [environment, setEnvironment] = useState('PRODUCAO');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const filters = {
    issuerId,
    from,
    to,
    environment
  };
  const valid = !!from && !!to && from <= to;
  const summary = useResource(isManager && valid ? backend.office.xmlSummaryQuery(filters) : null);
  async function download() {
    setBusy(true);
    setError(null);
    try {
      const blob = await backend.office.exportXml(filters);
      downloadBlob(blob, `xml-${environment.toLowerCase()}-${from}-${to}.zip`);
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  }
  return {
    issuerId,
    setIssuerId,
    companies,
    isManager,
    from,
    setFrom,
    to,
    setTo,
    environment,
    setEnvironment,
    busy,
    error,
    valid,
    summary,
    download
  };
}
