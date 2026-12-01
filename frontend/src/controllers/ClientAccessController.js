import { useEffect, useState } from 'react';
import { useAuth, useResource } from "../contexts/index.js";
import { today } from "../utils/formatters.js";
export function useConfigurationController({
  issuerId
}) {
  const {
    services: backend
  } = useAuth();
  const link = useResource(backend.clientAccess.linkQuery(issuerId));
  const config = useResource(backend.clientAccess.settingsQuery(issuerId));
  const services = useResource(backend.fiscalSettings.servicesQuery(issuerId, {
    competence: today()
  }));
  const users = useResource(backend.clientAccess.usersQuery(issuerId));
  const [form, setForm] = useState({
    version: 0,
    enabled: false,
    models: []
  });
  const [user, setUser] = useState({
    name: '',
    email: '',
    password: ''
  });
  const [busy, setBusy] = useState('');
  const [error, setError] = useState(null);
  const [notice, setNotice] = useState('');
  useEffect(() => {
    if (config.data) setForm(config.data);
  }, [config.data]);
  const names = [...new Set([...(services.data || []).map(s => s.values.variantName), ...form.models.map(m => m.variantName)])];
  function select(name, checked) {
    setForm(p => ({
      ...p,
      models: checked ? [...p.models, {
        variantName: name,
        municipalServiceCode: '',
        serviceMunicipality: '',
        pisCofinsCst: null,
        approximation: {
          mode: '',
          simples: null,
          federal: null,
          state: null,
          municipal: null
        }
      }] : p.models.filter(m => m.variantName !== name)
    }));
  }
  function change(name, key, value) {
    setForm(p => ({
      ...p,
      models: p.models.map(m => m.variantName === name ? {
        ...m,
        [key]: value
      } : m)
    }));
  }
  async function save(event) {
    event.preventDefault();
    setBusy('settings');
    setError(null);
    setNotice('');
    try {
      const saved = await backend.clientAccess.save(issuerId, form);
      setForm(saved);
      setNotice('Modelos e autorização salvos. Revisões ainda não transmitidas precisarão ser refeitas com a nova configuração.');
    } catch (e) {
      setError(e);
    } finally {
      setBusy('');
    }
  }
  async function createUser(event) {
    event.preventDefault();
    setBusy('user');
    setError(null);
    setNotice('');
    try {
      await backend.clientAccess.createUser(issuerId, user);
      setUser({
        name: '',
        email: '',
        password: ''
      });
      users.reload();
      setNotice('Acesso cadastrado. O cliente entra pelo endereço do sistema com o e-mail e a senha definidos.');
    } catch (e) {
      setError(e);
    } finally {
      setBusy('');
    }
  }
  return {
    link,
    config,
    services,
    users,
    form,
    setForm,
    user,
    setUser,
    busy,
    error,
    notice,
    setNotice,
    names,
    select,
    change,
    save,
    createUser
  };
}
