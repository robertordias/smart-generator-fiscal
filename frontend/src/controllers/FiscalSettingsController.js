import { blankPolicy } from "../models/forms/FiscalSettingsState.js";
import { useEffect, useState } from 'react';
import { useAuth, useResource, useWorkspace } from "../contexts/index.js";
import { today } from "../utils/formatters.js";
import { rates } from "../domain/fiscalConstants.js";
export function useFiscalSettingsController() {
  const {
    services: backend
  } = useAuth();
  const {
    companies,
    issuerId,
    setIssuerId,
    selectedIssuer,
    isManager
  } = useWorkspace();
  const [competence, setCompetence] = useState(today());
  const [variantName, setVariantName] = useState('Padrão');
  const services = useResource(issuerId && competence ? backend.fiscalSettings.servicesQuery(issuerId, {
    competence
  }) : null);
  useEffect(() => {
    setVariantName('Padrão');
  }, [issuerId]);
  useEffect(() => {
    if (services.data?.length) setVariantName(current => services.data.some(service => service.values.variantName === current) ? current : services.data[0].values.variantName);
  }, [services.data]);
  const policy = useResource(issuerId && competence ? backend.fiscalSettings.defaultsQuery(issuerId, {
    competence,
    variantName
  }) : null);
  const [open, setOpen] = useState(false);
  const [registrationOpen, setRegistrationOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [formIssuerId, setFormIssuerId] = useState(null);
  const [form, setForm] = useState(blankPolicy);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const [success, setSuccess] = useState(false);
  async function start(duplicate = false) {
    setEditing(null);
    setFormIssuerId(issuerId);
    setError(null);
    setBusy(true);
    try {
      const values = policy.data?.values || {
        ...blankPolicy(),
        cnae: (await backend.companies.getRegistration(issuerId)).cnae || ''
      };
      const next = {
        variantName: 'Padrão',
        nbs: '',
        ...values,
        effectiveFrom: today()
      };
      if (duplicate === true) {
        next.issWithheld = !values.issWithheld;
        const base = next.variantName.replace(/\s*[—-]\s*(com|sem) retenção(?: de ISS)?$/i, '');
        next.variantName = `${base} — ${next.issWithheld ? 'com' : 'sem'} retenção`.slice(0, 120);
      }
      setForm(next);
    } catch (e) {
      setForm(blankPolicy());
      setError(e);
    } finally {
      setBusy(false);
      setOpen(true);
    }
  }
  function edit() {
    setEditing({
      id: policy.data.id,
      version: policy.data.version
    });
    setFormIssuerId(issuerId);
    setForm({
      ...blankPolicy(),
      ...policy.data.values
    });
    setError(null);
    setOpen(true);
  }
  function change(key, value) {
    setForm(current => ({
      ...current,
      [key]: value
    }));
  }
  async function save(event) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      const body = {
        ...form,
        ...Object.fromEntries(rates.map(([key]) => [key, Number(form[key])]))
      };
      await backend.fiscalSettings.save(formIssuerId, editing, body);
      setCompetence(form.effectiveFrom);
      setVariantName(form.variantName);
      services.reload();
      policy.reload();
      setOpen(false);
      setSuccess(true);
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  }
  return {
    companies,
    issuerId,
    setIssuerId,
    selectedIssuer,
    isManager,
    competence,
    setCompetence,
    variantName,
    setVariantName,
    services,
    policy,
    open,
    setOpen,
    registrationOpen,
    setRegistrationOpen,
    editing,
    formIssuerId,
    form,
    error,
    busy,
    success,
    setSuccess,
    start,
    edit,
    change,
    save
  };
}
