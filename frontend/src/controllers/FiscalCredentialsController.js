import { useEffect, useState } from 'react';
import { useAuth, useResource, useWorkspace } from "../contexts/index.js";
import { initialProfile, initialProxy } from "../models/forms/FiscalCredentialsState.js";
export function useCredentialsController({
  fixedIssuerId,
  embedded = false,
  onConfigured,
  onBusyChange,
  focusMunicipalRegistration = false
}) {
  const {
    services: backend
  } = useAuth();
  const {
    issuerId: workspaceIssuerId,
    setIssuerId,
    companies,
    isManager
  } = useWorkspace();
  const issuerId = fixedIssuerId || workspaceIssuerId;
  const config = useResource(backend.nfse.configQuery());
  const certificates = useResource(isManager ? backend.credentials.certificatesQuery() : null);
  const storedProfile = useResource(issuerId ? backend.credentials.profileQuery(issuerId) : null);
  const registration = useResource(issuerId ? backend.companies.registrationQuery(issuerId) : null);
  const storedProxy = useResource(issuerId ? backend.credentials.proxyQuery(issuerId) : null);
  const [profile, setProfile] = useState(initialProfile);
  const [proxy, setProxy] = useState(initialProxy);
  const [open, setOpen] = useState(false);
  const [certificate, setCertificate] = useState({
    label: '',
    holderTaxId: '',
    password: ''
  });
  const [file, setFile] = useState(null);
  const [showPassword, setShowPassword] = useState(false);
  const [busy, setBusy] = useState('');
  const [error, setError] = useState(null);
  const [notice, setNotice] = useState('');
  const [proxyError, setProxyError] = useState(null);
  const [proxyAttempted, setProxyAttempted] = useState(false);
  const [proxySaved, setProxySaved] = useState(false);
  const proxyIssues = {
    certificateId: !proxy.certificateId,
    reference: !proxy.reference.trim()
  };
  function changeProxy(key, value) {
    setProxy(p => ({
      ...p,
      [key]: value
    }));
    setProxyError(null);
    setProxySaved(false);
  }
  useEffect(() => {
    onBusyChange?.(!!busy);
  }, [busy, onBusyChange]);
  useEffect(() => {
    if (storedProfile.data) setProfile(storedProfile.data);
  }, [storedProfile.data]);
  useEffect(() => {
    if (storedProxy.data) {
      const {
        certificateId,
        reference,
        validFrom,
        validTo,
        canIssue,
        canQuery,
        canCancel,
        active
      } = storedProxy.data;
      setProxy({
        certificateId,
        reference,
        validFrom,
        validTo,
        canIssue,
        canQuery,
        canCancel,
        active
      });
      setProxySaved(true);
    }
  }, [storedProxy.data]);
  function closeCertificate() {
    if (busy) return;
    setOpen(false);
    setFile(null);
    setShowPassword(false);
    setCertificate({
      label: '',
      holderTaxId: '',
      password: ''
    });
    setError(null);
  }
  async function importCertificate(event) {
    event.preventDefault();
    setError(null);
    if (!file) {
      setError(new Error('Selecione o arquivo A1 (.pfx ou .p12).'));
      return;
    }
    if (file.size > 1024 * 1024) {
      setError(new Error('O arquivo excede 1 MB.'));
      return;
    }
    setBusy('certificate');
    try {
      const bytes = new Uint8Array(await file.arrayBuffer());
      let binary = '';
      for (let offset = 0; offset < bytes.length; offset += 8192) binary += String.fromCharCode(...bytes.subarray(offset, offset + 8192));
      const imported = await backend.credentials.importCertificate({
        ...certificate,
        pfxBase64: btoa(binary)
      });
      setProxy(p => ({
        ...p,
        certificateId: imported.id
      }));
      setProxySaved(false);
      setCertificate({
        label: '',
        holderTaxId: '',
        password: ''
      });
      setFile(null);
      setShowPassword(false);
      setOpen(false);
      certificates.reload();
      onConfigured?.('certificate');
      setNotice('A1 validado e armazenado com proteção criptográfica.');
    } catch (e) {
      setError(e);
    } finally {
      setBusy('');
    }
  }
  async function save(event, kind) {
    event.preventDefault();
    event.stopPropagation();
    setError(null);
    if (kind === 'proxy') {
      setProxyAttempted(true);
      setProxyError(null);
      if (proxyIssues.certificateId || proxyIssues.reference) {
        setProxyError(new Error('Preencha os campos destacados antes de salvar a procuração.'));
        return;
      }
    }
    setBusy(kind);
    try {
      await backend.credentials.saveIssuer(issuerId, kind, kind === 'profile' ? {
        ...profile,
        lastDpsNumber: Number(profile.lastDpsNumber)
      } : {
        ...proxy,
        validFrom: proxy.validFrom || null,
        validTo: proxy.validTo || null
      });
      (kind === 'profile' ? storedProfile : storedProxy).reload();
      onConfigured?.(kind);
      setNotice(kind === 'profile' ? 'Enquadramento e série salvos.' : 'Procuração vinculada. A aceitação dos poderes será validada pelo Fisco.');
    } catch (e) {
      if (kind === 'proxy') setProxyError(e);else setError(e);
    } finally {
      setBusy('');
    }
  }
  async function revoke(id) {
    if (!window.confirm('Revogar este A1 no sistema? Novas assinaturas com ele serão bloqueadas.')) return;
    setBusy(id);
    setError(null);
    try {
      await backend.credentials.revoke(id);
      certificates.reload();
      setNotice('Certificado revogado no sistema.');
    } catch (e) {
      setError(e);
    } finally {
      setBusy('');
    }
  }
  const activeCertificates = certificates.data?.filter(c => c.status === 'ACTIVE') || [];
  const change = (key, value) => setProfile(p => ({
    ...p,
    [key]: value
  }));
  return {
    setIssuerId,
    companies,
    isManager,
    issuerId,
    config,
    certificates,
    storedProfile,
    registration,
    storedProxy,
    profile,
    proxy,
    open,
    setOpen,
    certificate,
    setCertificate,
    file,
    setFile,
    showPassword,
    setShowPassword,
    busy,
    error,
    setError,
    notice,
    setNotice,
    proxyError,
    proxyAttempted,
    proxySaved,
    proxyIssues,
    changeProxy,
    closeCertificate,
    importCertificate,
    save,
    revoke,
    activeCertificates,
    change
  };
}
