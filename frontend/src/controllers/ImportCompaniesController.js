import { toCompanyImportRequest } from '../dtos/requests/companyRequests.js';
import { useState } from 'react';
import { useAuth } from "../contexts/index.js";
export function useImportCompaniesController({
  onClose,
  onImported
}) {
  const {
    services: backend
  } = useAuth();
  const [file, setFile] = useState(null);
  const [report, setReport] = useState(null);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const [saved, setSaved] = useState(false);
  const [page, setPage] = useState(1);
  const [corrections, setCorrections] = useState({});
  const [editing, setEditing] = useState(null);
  const [correctionError, setCorrectionError] = useState(null);
  const [importedCount, setImportedCount] = useState(0);
  async function preview(event) {
    const selected = event.target.files?.[0];
    event.target.value = '';
    if (!selected) return;
    setFile(null);
    setReport(null);
    setSaved(false);
    setError(null);
    setPage(1);
    setCorrections({});
    setEditing(null);
    setImportedCount(0);
    if (selected.size > 1024 * 1024) {
      setError(new Error('Selecione um CSV de até 1 MB.'));
      return;
    }
    setBusy(true);
    try {
      const result = await backend.companies.previewImport(toCompanyImportRequest(selected, {}));
      setFile(selected);
      setReport(result);
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  }
  async function correct(values) {
    if (!editing || busy) return;
    const next = {
      ...corrections,
      [editing.line]: {
        ...corrections[editing.line],
        ...values
      }
    };
    setBusy(true);
    setCorrectionError(null);
    setError(null);
    try {
      const result = await backend.companies.previewImport(toCompanyImportRequest(file, next));
      setCorrections(next);
      setReport(result);
      setSaved(false);
      const row = result.rows.find(item => item.line === editing.line);
      if (row?.status === 'INVALID') {
        setEditing(row);
        setCorrectionError(new Error('Ainda há campos inválidos. Confira os valores indicados.'));
      } else setEditing(null);
    } catch (e) {
      setCorrectionError(e);
    } finally {
      setBusy(false);
    }
  }
  async function save() {
    if (!file || saved || busy) return;
    setError(null);
    setBusy(true);
    try {
      const result = await backend.companies.importCompanies(toCompanyImportRequest(file, corrections));
      setReport(result);
      setImportedCount(count => count + result.imported);
      setSaved(true);
      setPage(1);
      onImported();
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  }
  return {
    file,
    report,
    error,
    busy,
    saved,
    page,
    setPage,
    editing,
    setEditing,
    correctionError,
    setCorrectionError,
    importedCount,
    preview,
    correct,
    save
  };
}
