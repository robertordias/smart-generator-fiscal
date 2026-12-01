import { useEffect, useRef, useState } from 'react';
import { useAuth, useResource, useWorkspace } from "../contexts/index.js";
import { defaultTaxes, quote, taxFields } from "../domain/invoiceCalculations.js";
import useInvoiceDraft from "./useInvoiceDraft.js";
import { blankAddress, blankRecipient } from "../models/forms/NewDraftState.js";
export function useInvoiceEditorController({
  storageKey
}) {
  const {
    services: backend
  } = useAuth();
  const draftStorage = useInvoiceDraft(storageKey);
  const {
    form: storedForm,
    field,
    automatic
  } = draftStorage;
  const restoringPolicy = useRef(draftStorage.restored);
  const {
    companies,
    issuerId,
    setIssuerId,
    selectedIssuer,
    isManager
  } = useWorkspace();
  const [step, setStep] = field('step');
  const [competence, setCompetence] = field('competence');
  const [variantName, setVariantName] = field('variantName');
  const services = useResource(issuerId ? backend.fiscalSettings.servicesQuery(issuerId, {
    competence
  }) : null);
  const policy = useResource(issuerId ? backend.fiscalSettings.defaultsQuery(issuerId, {
    competence,
    variantName
  }) : null);
  const recipients = useResource(issuerId ? backend.recipients.listQuery(issuerId) : null);
  const config = useResource(backend.nfse.configQuery());
  const profile = useResource(issuerId ? backend.credentials.profileQuery(issuerId) : null);
  const proxy = useResource(issuerId ? backend.credentials.proxyQuery(issuerId) : null);
  const [recipientId, setRecipientId] = field('recipientId');
  const [recipient, setRecipient] = field('recipient');
  const [editor, setEditor] = useState(false);
  const [items, setItems] = field('items');
  const [quantity, setQuantity] = field('quantity');
  const [unitPrice, setUnitPrice] = field('unitPrice');
  const [manual, setManual] = field('manual');
  const [description, setDescription] = field('description');
  const [reason, setReason] = field('reason');
  const [paymentMethod, setPaymentMethod] = field('paymentMethod');
  const [dueDate, setDueDate] = field('dueDate');
  const [discount, setDiscount] = field('discount');
  const [discountType, setDiscountType] = field('discountType');
  const [complement, setComplement] = field('complement');
  const [serviceMunicipality, setServiceMunicipality] = field('serviceMunicipality');
  const [useIssuerMunicipality, setUseIssuerMunicipality] = field('useIssuerMunicipality');
  const [municipalServiceCode, setMunicipalServiceCode] = field('municipalServiceCode');
  const [taxes, setTaxes] = field('taxes');
  const [cst, setCst] = field('cst');
  const [approxMode, setApproxMode] = field('approxMode');
  const [approx, setApprox] = field('approx');
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const [outcome, setOutcome] = useState(null);
  const [details, setDetails] = useState(false);
  const [confirm, setConfirm] = useState(null);
  const [typed, setTyped] = useState('');
  const [setupOpen, setSetupOpen] = useState(false);
  const attempt = useRef(storedForm.savedAttempt);
  const values = policy.data?.values;
  const unconditional = discountType === 'UNCONDITIONAL' ? discount || '0' : '0';
  const conditional = discountType === 'CONDITIONAL' ? discount || '0' : '0';
  const totals = quote(items, unconditional, conditional, taxes);
  const resolvedDescription = manual ? description : values?.description || '';
  const changedTaxes = !!values && taxFields.some(([key,, rate]) => key === 'iss' ? taxes.iss.enabled !== values.issWithheld || Number(taxes.iss.rate) !== Number(values.issRate) : Number(taxes[key].enabled ? taxes[key].rate : 0) !== Number(values[rate]));
  const missingSetup = profile.error || (proxy.error?.status === 422 ? new Error(`Cadastre uma vez a procuração para ${selectedIssuer?.name || 'este prestador'}. O vínculo com o A1 ficará salvo para as próximas notas desta empresa.`) : proxy.error) || (!config.data?.vaultConfigured || !config.data?.trustConfigured ? new Error('Configure o A1, a procuração e o enquadramento do emitente antes de gerar a nota.') : null);
  useEffect(() => {
    if (services.data?.length && !draftStorage.restored) automatic('variantName', current => services.data.some(service => service.values.variantName === current) ? current : services.data[0].values.variantName);
  }, [services.data]);
  useEffect(() => {
    if (!values) return;
    if (restoringPolicy.current) {
      restoringPolicy.current = false;
      return;
    }
    automatic('taxes', defaultTaxes(values, totals.issBase));
    automatic('manual', false);
    automatic('description', '');
    automatic('reason', '');
  }, [policy.data?.id]);
  useEffect(() => {
    automatic('taxes', current => Object.fromEntries(Object.entries(current).map(([key, tax]) => [key, {
      ...tax,
      base: key === 'iss' || !tax.manualBase ? totals.issBase : tax.base
    }])));
  }, [totals.issBase]);
  useEffect(() => {
    if (!storedForm.pendingEmission || busy || outcome) return;
    let active = true;
    const {
      noteId,
      draftId
    } = storedForm.pendingEmission;
    Promise.all([backend.nfse.get(noteId), backend.drafts.get(draftId)]).then(([note, draft]) => {
      if (!active) return;
      if (['AUTHORIZED', 'REJECTED', 'CANCELLED'].includes(note.status)) draftStorage.clear();
      setOutcome({
        kind: 'pending',
        draft,
        note
      });
    }).catch(e => {
      if (active) setError(e);
    });
    return () => {
      active = false;
    };
  }, [storedForm.pendingEmission, busy, outcome]);
  function chooseRecipient(saved) {
    setRecipientId(saved?.id || '');
    setRecipient(saved ? {
      ...saved.values,
      email: saved.values.email || '',
      address: saved.values.address ? {
        ...saved.values.address
      } : blankAddress()
    } : blankRecipient());
  }
  function taxChange(key, field, value) {
    setTaxes(current => ({
      ...current,
      [key]: {
        ...current[key],
        [field]: value,
        ...(field === 'base' ? {
          manualBase: true
        } : {})
      }
    }));
  }
  function fail(message) {
    setError(new Error(message));
    return false;
  }
  function valid(stage) {
    if (!issuerId || !competence) return fail('Selecione o emitente e a competência.');
    if (!useIssuerMunicipality && !serviceMunicipality) return fail('Selecione o município da prestação ou marque Usar município do prestador.');
    if (!recipient.name.trim() || !/^(\d{11}|\d{14})$/.test(recipient.taxId)) return fail('Informe o CPF/CNPJ e o nome do tomador.');
    if (stage >= 1 && (!values || !items.length || Number(totals.gross) <= 0)) return fail('Selecione o serviço e adicione pelo menos um item com valor positivo.');
    if (stage >= 2 && profile.data?.simplesOption === '2' && taxes.iss.enabled) return fail('MEI não pode emitir com ISS retido (E0583). Desmarque ISS na seção Retenções e deduções.');
    if (stage >= 2 && taxes.iss.enabled && !recipient.address) return fail('Informe o endereço completo do tomador para emitir com ISS retido. Volte à etapa Documento e destinatário.');
    if (stage >= 2 && (Number(totals.net) < 0 || Number(discount) < 0)) return fail('Revise os descontos e as retenções: o líquido estimado não pode ser negativo.');
    if (stage >= 2 && (manual || changedTaxes) && !reason.trim()) return fail('Justifique as alterações na descrição, nas alíquotas ou nas retenções do padrão.');
    setError(null);
    return true;
  }
  function addItem() {
    if (!values || Number(quantity) <= 0 || Number(unitPrice) <= 0) return fail('Informe quantidade e valor unitário maiores que zero.');
    if (items.length >= 20) return fail('Adicione até 20 itens por nota.');
    setItems(current => [...current, {
      quantity,
      unitPrice
    }]);
    setQuantity('1');
    setUnitPrice('');
    setError(null);
  }
  function body() {
    return {
      issuerId,
      competence,
      variantName,
      amount: totals.gross,
      ...(manual ? {
        description
      } : {}),
      ...(reason.trim() ? {
        overrideReason: reason.trim()
      } : {}),
      commercial: {
        recipient: {
          ...recipient,
          name: recipient.name.trim(),
          email: recipient.email.trim() || null
        },
        items,
        paymentMethod,
        dueDate: dueDate || null,
        unconditionalDiscount: unconditional,
        conditionalDiscount: conditional,
        complement: complement.trim(),
        serviceMunicipality: useIssuerMunicipality ? selectedIssuer?.municipality || '' : serviceMunicipality,
        municipalServiceCode,
        taxes: {
          ...Object.fromEntries(taxFields.map(([key]) => [key, {
            enabled: taxes[key].enabled,
            rate: taxes[key].rate || '0',
            base: taxes[key].base || '0'
          }])),
          pisCofinsCst: cst
        },
        approximation: approxMode ? {
          mode: approxMode,
          ...Object.fromEntries(Object.entries(approx).map(([key, value]) => [key, value === '' ? null : value]))
        } : null
      }
    };
  }
  async function save(generate = false) {
    if (busy || !valid(2)) return;
    if (generate && !approxMode) return fail('Escolha como informar os tributos aproximados antes de gerar a nota.');
    setBusy(true);
    setError(null);
    try {
      const payload = body();
      const serialized = JSON.stringify(payload);
      if (attempt.current?.body !== serialized) {
        attempt.current = {
          body: serialized,
          key: crypto.randomUUID()
        };
        draftStorage.commit({
          savedAttempt: attempt.current
        });
      }
      const draft = await backend.drafts.create(payload, attempt.current.key);
      if (generate) {
        setConfirm(draft);
        setTyped('');
      } else setOutcome({
        kind: 'draft',
        draft
      });
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  }
  async function generate(event) {
    event.preventDefault();
    if (busy || missingSetup || profile.loading || proxy.loading || config.loading || typed !== selectedIssuer?.cnpj) return;
    setBusy(true);
    setError(null);
    let prepared = null;
    try {
      prepared = await backend.nfse.prepare({
        draftId: confirm.id,
        recipient: null,
        serviceMunicipality: '',
        municipalServiceCode: '',
        nbs: ''
      });
      draftStorage.commit({
        pendingEmission: {
          noteId: prepared.id,
          draftId: confirm.id
        }
      });
      const note = await backend.nfse.transmit(prepared.id, {
        confirmIssuerTaxId: typed
      });
      if (['AUTHORIZED', 'REJECTED', 'CANCELLED'].includes(note.status)) draftStorage.clear();
      setOutcome({
        kind: 'note',
        draft: confirm,
        note
      });
      setConfirm(null);
    } catch (e) {
      setError(e);
      if (prepared) {
        setOutcome({
          kind: 'pending',
          draft: confirm,
          note: prepared
        });
        setConfirm(null);
      }
    } finally {
      setBusy(false);
    }
  }
  function next(event) {
    event.preventDefault();
    if (step < 2) {
      if (valid(step)) setStep(step + 1);
    } else save(isManager);
  }
  function restart() {
    draftStorage.reset(values);
    setOutcome(null);
    setError(null);
    setConfirm(null);
    setTyped('');
    setEditor(false);
    attempt.current = null;
  }
  function cancelFilling() {
    if (window.confirm('Cancelar o preenchimento e apagar os dados salvos neste navegador?')) restart();
  }
  return {
    draftStorage,
    storedForm,
    companies,
    issuerId,
    setIssuerId,
    selectedIssuer,
    isManager,
    step,
    setStep,
    competence,
    setCompetence,
    variantName,
    setVariantName,
    services,
    policy,
    recipients,
    config,
    profile,
    proxy,
    recipientId,
    recipient,
    setRecipient,
    editor,
    setEditor,
    items,
    setItems,
    quantity,
    setQuantity,
    unitPrice,
    setUnitPrice,
    manual,
    setManual,
    setDescription,
    reason,
    setReason,
    paymentMethod,
    setPaymentMethod,
    dueDate,
    setDueDate,
    discount,
    setDiscount,
    discountType,
    setDiscountType,
    complement,
    setComplement,
    serviceMunicipality,
    setServiceMunicipality,
    useIssuerMunicipality,
    setUseIssuerMunicipality,
    municipalServiceCode,
    setMunicipalServiceCode,
    taxes,
    cst,
    setCst,
    approxMode,
    setApproxMode,
    approx,
    setApprox,
    error,
    busy,
    outcome,
    details,
    setDetails,
    confirm,
    setConfirm,
    typed,
    setTyped,
    setupOpen,
    setSetupOpen,
    values,
    totals,
    resolvedDescription,
    changedTaxes,
    missingSetup,
    chooseRecipient,
    taxChange,
    addItem,
    save,
    generate,
    next,
    restart,
    cancelFilling
  };
}
