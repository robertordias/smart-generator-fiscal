import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth, useWorkspace } from "../contexts/index.js";
export function useCompaniesController() {
  const {
    services: backend
  } = useAuth();
  const {
    companies,
    isManager,
    setIssuerId
  } = useWorkspace();
  const navigate = useNavigate();
  const [importOpen, setImportOpen] = useState(false);
  const [detail, setDetail] = useState(null);
  const [search, setSearch] = useState('');
  const [open, setOpen] = useState(false);
  const [form, setForm] = useState({
    name: '',
    cnpj: '',
    municipality: ''
  });
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const [success, setSuccess] = useState(false);
  const items = companies.data?.filter(company => company.matches(search)) || [];
  async function save(event) {
    event.preventDefault();
    setError(null);
    setBusy(true);
    try {
      const company = await backend.companies.create({
        ...form,
        name: form.name.trim()
      });
      companies.reload();
      await setIssuerId(company.id);
      setOpen(false);
      setSuccess(true);
      setForm({
        name: '',
        cnpj: '',
        municipality: ''
      });
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  }
  async function configure(company) {
    if ((await setIssuerId(company.id)) === false) return;
    navigate('/configuracoes-fiscais');
  }
  return {
    companies,
    isManager,
    importOpen,
    setImportOpen,
    detail,
    setDetail,
    search,
    setSearch,
    open,
    setOpen,
    form,
    setForm,
    error,
    setError,
    busy,
    success,
    setSuccess,
    items,
    save,
    configure
  };
}
