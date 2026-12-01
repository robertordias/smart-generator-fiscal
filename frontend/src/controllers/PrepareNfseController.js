import { useEffect, useState } from 'react';
import { useAuth, useResource, useWorkspace } from "../contexts/index.js";
import { ns, tag } from "../models/forms/PrepareNfseState.js";
export function usePrepareNfseController({
  initialDraftId = '',
  onClose,
  onPrepared
}) {
  const {
    services: backend
  } = useAuth();
  const {
    issuerId,
    companies
  } = useWorkspace();
  const [draftId, setDraftId] = useState(initialDraftId);
  const drafts = useResource(backend.drafts.listQuery({
    issuerId,
    size: 100
  }));
  const selected = useResource(draftId ? backend.drafts.getQuery(draftId) : null);
  const recipients = useResource(selected.data ? backend.recipients.listQuery(selected.data.issuerId) : null);
  const [recipientId, setRecipientId] = useState('');
  const [recipientEditor, setRecipientEditor] = useState(false);
  const grant = useResource(selected.data ? backend.credentials.proxyQuery(selected.data.issuerId) : null);
  const profile = useResource(selected.data ? backend.credentials.profileQuery(selected.data.issuerId) : null);
  const [form, setForm] = useState({
    taxId: '',
    name: '',
    email: '',
    serviceMunicipality: '',
    municipalServiceCode: '',
    nbs: '',
    advancedDpsXml: '',
    ibsCbsXml: '',
    totalTaxesXml: '',
    federalTaxesXml: ''
  });
  const [address, setAddress] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const [review, setReview] = useState(false);
  const [federal, setFederal] = useState(false);
  const [totalsMode, setTotalsMode] = useState('');
  const [totals, setTotals] = useState({
    simples: '',
    federal: '',
    state: '',
    municipal: ''
  });
  const [federalValues, setFederalValues] = useState({
    irrf: '',
    csll: '',
    cp: '',
    pisEnabled: false,
    cst: '01',
    base: '',
    pis: '',
    cofins: '',
    pisRate: '',
    cofinsRate: '',
    retained: '1'
  });
  const change = (key, value) => {
    setForm(f => ({
      ...f,
      [key]: value
    }));
    setReview(false);
  };
  const draft = selected.data;
  const defaults = draft?.snapshot.defaults.values;
  const commercial = draft?.snapshot.commercial;
  useEffect(() => {
    setForm(f => ({
      ...f,
      taxId: commercial?.recipient.taxId || '',
      name: commercial?.recipient.name || '',
      email: commercial?.recipient.email || '',
      nbs: defaults?.nbs || '',
      serviceMunicipality: commercial?.serviceMunicipality || '',
      municipalServiceCode: commercial?.municipalServiceCode || ''
    }));
    setAddress(commercial?.recipient.address || null);
    setTotalsMode(commercial?.approximation?.mode || '');
    setTotals({
      simples: commercial?.approximation?.simples ?? '',
      federal: commercial?.approximation?.federal ?? '',
      state: commercial?.approximation?.state ?? '',
      municipal: commercial?.approximation?.municipal ?? ''
    });
    setRecipientId('');
    setReview(false);
    setRecipientEditor(false);
  }, [draft?.id]);
  function useRecipient(saved) {
    setRecipientId(saved?.id || '');
    const values = saved?.values || {};
    setForm(f => ({
      ...f,
      taxId: values.taxId || '',
      name: values.name || '',
      email: values.email || ''
    }));
    setAddress(values.address ? {
      ...values.address
    } : saved ? {
      municipality: '',
      zip: '',
      street: '',
      number: '',
      neighborhood: ''
    } : null);
    setReview(false);
  }
  const expectedFederal = defaults && ['irrfRate', 'pisRate', 'cofinsRate', 'csllRate', 'inssRate'].some(key => Number(defaults[key]) > 0);
  const missingSetup = grant.error || profile.error;
  async function submit(event) {
    event.preventDefault();
    setError(null);
    if (defaults?.issWithheld && !address && !form.advancedDpsXml) {
      setError(new Error(commercial ? 'Este rascunho não possui endereço do tomador e tem ISS retido. Corrija o cadastro e crie um novo rascunho.' : 'Informe o endereço completo do tomador para emitir com ISS retido.'));
      return;
    }
    if (!review) {
      setReview(true);
      return;
    }
    setBusy(true);
    try {
      let federalXml = form.federalTaxesXml;
      if (federal) {
        federalXml = `<tribFed xmlns="${ns}">`;
        if (federalValues.pisEnabled) {
          federalXml += `<piscofins>${tag('CST', federalValues.cst)}${tag('vBCPisCofins', federalValues.base)}${tag('pAliqPis', federalValues.pisRate)}${tag('pAliqCofins', federalValues.cofinsRate)}${tag('vPis', federalValues.pis)}${tag('vCofins', federalValues.cofins)}${tag('tpRetPisCofins', federalValues.retained)}</piscofins>`;
        }
        if (federalValues.cp !== '') federalXml += tag('vRetCP', federalValues.cp);
        if (federalValues.irrf !== '') federalXml += tag('vRetIRRF', federalValues.irrf);
        if (federalValues.csll !== '') federalXml += tag('vRetCSLL', federalValues.csll);
        federalXml += '</tribFed>';
      }
      let totalsXml = form.totalTaxesXml;
      if (!totalsXml && totalsMode) {
        const content = totalsMode === 'NONE' ? tag('indTotTrib', 0) : totalsMode === 'SIMPLES' ? tag('pTotTribSN', totals.simples) : `<pTotTrib>${tag('pTotTribFed', totals.federal)}${tag('pTotTribEst', totals.state)}${tag('pTotTribMun', totals.municipal)}</pTotTrib>`;
        totalsXml = `<totTrib xmlns="${ns}">${content}</totTrib>`;
      }
      const result = await backend.nfse.prepare({
        draftId,
        recipient: form.advancedDpsXml ? null : {
          taxId: form.taxId,
          name: form.name,
          email: form.email || null,
          address
        },
        serviceMunicipality: form.serviceMunicipality || '',
        municipalServiceCode: form.municipalServiceCode || '',
        nbs: form.nbs || '',
        advancedDpsXml: form.advancedDpsXml || null,
        federalTaxesXml: federalXml || null,
        totalTaxesXml: totalsXml || null,
        ibsCbsXml: form.ibsCbsXml || null
      });
      onPrepared(result);
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  }
  const fed = (key, value) => {
    setFederalValues(v => ({
      ...v,
      [key]: value
    }));
    setReview(false);
  };
  return {
    companies,
    draftId,
    setDraftId,
    drafts,
    selected,
    recipients,
    recipientId,
    recipientEditor,
    setRecipientEditor,
    grant,
    profile,
    form,
    address,
    setAddress,
    busy,
    error,
    setError,
    review,
    setReview,
    federal,
    setFederal,
    totalsMode,
    setTotalsMode,
    totals,
    setTotals,
    federalValues,
    change,
    draft,
    defaults,
    commercial,
    useRecipient,
    expectedFederal,
    missingSetup,
    submit,
    fed
  };
}
