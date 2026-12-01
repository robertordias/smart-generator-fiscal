import { useEffect, useState } from 'react';
import { Alert, Box, Button, Chip, Dialog, DialogActions, DialogContent, DialogTitle, MenuItem, Paper, TextField, Typography } from '@mui/material';
import AddRounded from '@mui/icons-material/AddRounded';
import { useAuth, useResource } from '../context';
import { date, money, today } from '../api';
import { ErrorBox, FieldValue, Loading, PageHeading } from '../components/Common';
import RecipientEditor from '../components/RecipientEditor';
import ShareNote from '../components/ShareNote';

const empty = () => ({ competence: today(), recipientId: '', model: '', amount: '', complement: '', draftId: '', noteId: '', key: '', signature: '' });
export default function ClientIssue() {
  const { user } = useAuth();
  return <Issue key={`${user.tenantId}-${user.username}-${user.issuerId}`} user={user} />;
}
function Issue({ user }) {
  const { api } = useAuth();
  const storageKey = `fiscal:client-issue:v1:${user.tenantId}:${user.username}:${user.issuerId}`;
  const [form, setForm] = useState(() => {
    try { const saved = JSON.parse(localStorage.getItem(storageKey)); if (saved?.version === 1 && saved.form && (!saved.updatedAt || Date.now()-Date.parse(saved.updatedAt)>86400000)) { const minimal={...empty(),noteId:saved.form.noteId||'',draftId:saved.form.draftId||''}; localStorage.setItem(storageKey,JSON.stringify({version:1,updatedAt:new Date().toISOString(),form:minimal})); return minimal; } if (saved?.version === 1 && saved.form && typeof saved.form.competence === 'string') return { ...empty(), ...Object.fromEntries(Object.entries(saved.form).filter(([k,v]) => Object.hasOwn(empty(), k) && typeof v === 'string')) }; } catch { /* Start a clean form if unavailable. */ }
    return empty();
  });
  const [storageError, setStorageError] = useState(false);
  function commit(next) {
    setForm(next);
    try { localStorage.setItem(storageKey, JSON.stringify({ version: 1, updatedAt: new Date().toISOString(), form: next })); setStorageError(false); }
    catch { setStorageError(true); }
  }
  function field(key, value) { commit({ ...form, [key]: value, draftId: '', key: '', signature: '' }); setDraft(null); }
  const setup = useResource(`/client/setup?competence=${form.competence || today()}`);
  const recipients = useResource(user.issuerId ? `/issuers/${user.issuerId}/recipients` : null);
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
    api(`/nfse/notes/${form.noteId}`, { signal: controller.signal }).then(setNote).catch(e => { if (e.name !== 'AbortError') setError(e); });
    return () => controller.abort();
  }, [api, form.noteId, note?.id]);
  useEffect(() => {
    if (!form.draftId || form.noteId || draft?.id === form.draftId) return;
    const controller = new AbortController();
    api(`/client/drafts/${form.draftId}`, { signal: controller.signal }).then(result => { setDraft(result); setReview(true); }).catch(e => { if (e.name !== 'AbortError') setError(e); });
    return () => controller.abort();
  }, [api, form.draftId, form.noteId, draft?.id]);
  async function prepareReview(event) {
    event.preventDefault(); setBusy('review'); setError(null);
    const body = { competence: form.competence, model: form.model, settingsVersion: setup.data?.version, recipientId: form.recipientId, amount: form.amount, complement: form.complement };
    const signature = JSON.stringify(body);
    const key = form.signature === signature && form.key ? form.key : crypto.randomUUID();
    const pending = { ...form, key, signature }; commit(pending);
    try { const result = await api('/client/drafts', { method: 'POST', headers: { 'Idempotency-Key': key }, body }); setDraft(result); commit({ ...pending, draftId: result.id }); setReview(true); }
    catch (e) { setError(e); } finally { setBusy(''); }
  }
  async function issue() {
    setBusy('issue'); setError(null);
    try {
      const prepared = note || await api(`/client/drafts/${draft.id}/prepare`, { method: 'POST' });
      setNote(prepared); commit({ ...form, noteId: prepared.id }); setReview(false);
      const result = await api(`/nfse/notes/${prepared.id}/transmit`, { method: 'POST', body: { confirmIssuerTaxId: setup.data.issuer.cnpj } });
      setNote(result);
      if (result.status === 'AUTHORIZED' || result.status === 'CANCELLED') commit({ ...empty(), noteId: result.id });
    } catch (e) { setError(e); } finally { setBusy(''); }
  }
  async function query() {
    setBusy('query'); setError(null);
    try { const result = await api(`/nfse/notes/${note.id}/query`, { method: 'POST' }); setNote(result); if (['AUTHORIZED','CANCELLED'].includes(result.status)) commit({ ...empty(), noteId: result.id }); }
    catch (e) { setError(e); } finally { setBusy(''); }
  }
  async function download() {
    setBusy('download'); setError(null);
    try { const blob = await api(`/nfse/notes/${note.id}/files/xml`, { responseType: 'blob' }); const url = URL.createObjectURL(blob); const anchor = document.createElement('a'); anchor.href = url; anchor.download = `nfse-${note.officialNumber}.xml`; anchor.click(); setTimeout(() => URL.revokeObjectURL(url), 1000); }
    catch (e) { setError(e); } finally { setBusy(''); }
  }
  function restart() { setNote(null); setDraft(null); setReview(false); setError(null); commit({ ...form, draftId: '', noteId: '', key: '', signature: '' }); }
  const selected = setup.data?.models.find(m => m.name === form.model);
  return <><PageHeading title="Emitir nota de serviço" subtitle={setup.data?.issuer.name || 'Preencha os dados comerciais. O contador cuida da configuração fiscal.'} />
    <ErrorBox error={error || setup.error || recipients.error} />
    {storageError && <Alert severity="warning" sx={{ mb: 2 }}>Não foi possível preservar o formulário neste navegador. Mantenha esta página aberta até concluir.</Alert>}
    {setup.loading ? <Loading /> : setup.data && <Alert severity={setup.data.environment === 'PRODUCAO' ? 'warning' : 'info'} sx={{ mb: 3 }}>{setup.data.environment === 'PRODUCAO' ? 'Produção: a emissão gera documento com validade fiscal.' : 'Homologação: documentos de teste, sem validade fiscal.'} Os modelos e impostos são definidos pelo seu contador.</Alert>}
    {note ? <Paper variant="outlined" sx={{ p: 3 }}><Typography variant="h6">{note.status === 'AUTHORIZED' ? 'Nota autorizada' : note.status === 'REJECTED' ? 'Nota rejeitada' : note.status === 'CANCELLED' ? 'Nota cancelada' : 'Acompanhar emissão'}</Typography>{note.lastMessage && <Alert severity={note.status === 'REJECTED' ? 'error' : 'info'} sx={{ my: 2 }}>{note.lastMessage} {note.lastCode && `(${note.lastCode})`}</Alert>}
      <Box className="field-grid" sx={{ my: 3 }}><FieldValue label="Valor">{money(note.amount)}</FieldValue><FieldValue label="Competência">{date(note.competence)}</FieldValue><FieldValue label="NFS-e">{note.officialNumber || 'Aguardando autorização'}</FieldValue><FieldValue label="Situação">{{ PREPARED: 'Pronta para transmissão', SENDING: 'Em transmissão', UNKNOWN: 'Resultado pendente', AUTHORIZED: 'Autorizada', REJECTED: 'Rejeitada', CANCELLED: 'Cancelada', CANCEL_UNKNOWN: 'Cancelamento pendente' }[note.status] || note.status}</FieldValue></Box>
      <Box sx={{ display: 'flex', gap: 1, flexWrap: 'wrap' }}>{note.officialNumber && <Button variant="outlined" disabled={!!busy} onClick={download}>Baixar XML</Button>}{note.consultationUrl && <Button component="a" href={note.consultationUrl} target="_blank" rel="noopener noreferrer" variant="outlined">Abrir DANFSe oficial</Button>}{note.officialNumber && <Button disabled={!!busy} onClick={() => setSharing(true)}>Compartilhar nota</Button>}<Button disabled={!!busy} onClick={query}>Consultar resultado</Button>{(note.status === 'PREPARED' || note.status === 'UNKNOWN' && note.retryAllowed) && <Button disabled={!!busy || !setup.data?.enabled} onClick={() => setReview(true)}>Revisar transmissão da mesma DPS</Button>}{['AUTHORIZED','REJECTED','CANCELLED'].includes(note.status) && <Button variant="contained" disabled={!!busy} onClick={restart}>Nova emissão</Button>}</Box>
      {!['AUTHORIZED','REJECTED','CANCELLED'].includes(note.status) && <Typography variant="body2" color="text.secondary" sx={{ mt: 2 }}>A DPS ainda não é uma nota autorizada. Consulte o resultado antes de tentar novamente. Reabrir esta página não transmite documentos.</Typography>}
    </Paper> : form.noteId ? <Paper variant="outlined" sx={{ p: 3 }}><Typography variant="h6">Recuperar emissão em andamento</Typography><Typography variant="body2" sx={{ my: 2 }}>Estamos consultando a emissão anterior. Aguarde o resultado antes de preparar outra nota.</Typography><Button disabled={!!busy} onClick={async () => { setBusy('recover'); setError(null); try { setNote(await api(`/nfse/notes/${form.noteId}`)); } catch (e) { setError(e); } finally { setBusy(''); } }}>Consultar emissão salva</Button></Paper> : !setup.loading && !setup.error && !setup.data?.enabled ? <Alert severity="info">A emissão da sua empresa ainda não foi liberada. Solicite ao contador a autorização e os modelos de serviço.</Alert> : setup.data?.enabled && <Paper component="form" onSubmit={prepareReview} variant="outlined" sx={{ p: 3 }}>
      <Typography variant="h6" sx={{ mb: 3 }}>Dados da nota</Typography><Box className="form-stack">
        <TextField required type="date" label="Competência do serviço" value={form.competence} disabled={!!busy} onChange={e => field('competence', e.target.value)} slotProps={{ inputLabel: { shrink: true } }} />
        <Box sx={{ display: 'flex', gap: 2, flexWrap: 'wrap' }}><TextField select required label="Tomador do serviço" value={recipients.data?.some(r => r.id === form.recipientId) ? form.recipientId : ''} disabled={!!busy || recipients.loading} onChange={e => field('recipientId', e.target.value)} sx={{ flex: 1, minWidth: 220 }}><MenuItem value="">Selecione</MenuItem>{recipients.data?.map(r => <MenuItem key={r.id} value={r.id}>{r.values.name} · {r.values.taxId}</MenuItem>)}</TextField><Button startIcon={<AddRounded />} variant="outlined" disabled={!!busy} onClick={() => setEditor(true)}>Cadastrar tomador</Button></Box>
        <TextField select required label="Modelo de serviço" value={selected ? form.model : ''} disabled={!!busy || setup.loading} onChange={e => field('model', e.target.value)}><MenuItem value="">Selecione</MenuItem>{setup.data.models.map(model => <MenuItem key={model.name} value={model.name}>{model.name}</MenuItem>)}</TextField>
        {!setup.data.models.length && <Alert severity="info">Não há modelos liberados e vigentes nesta competência. Solicite a configuração ao contador.</Alert>}
        {selected && <Box sx={{ p: 2, bgcolor: 'background.default', borderRadius: 2 }}><Typography variant="body2">{selected.description}</Typography><Chip size="small" label="Modelo fiscal protegido pelo contador" sx={{ mt: 1 }} /></Box>}
        <TextField required label="Valor do serviço (R$)" type="number" value={form.amount} disabled={!!busy} onChange={e => field('amount', e.target.value)} slotProps={{ htmlInput: { min: .01, max: 999999999999, step: .01 } }} />
        <TextField label="Complemento da descrição (opcional)" multiline minRows={3} value={form.complement} disabled={!!busy} onChange={e => field('complement', e.target.value)} slotProps={{ htmlInput: { maxLength: 600 } }} helperText="Acrescente somente os detalhes comerciais deste serviço." />
        <Button variant="contained" type="submit" disabled={!!busy || !selected || !form.recipientId}>{busy === 'review' ? 'Preparando revisão…' : 'Revisar nota'}</Button>
      </Box>
    </Paper>}
    {editor && <RecipientEditor issuerId={user.issuerId} onClose={() => setEditor(false)} onSaved={recipient => { recipients.reload(); field('recipientId', recipient.id); setEditor(false); }} />}
    <Dialog open={review} fullWidth maxWidth="sm" onClose={() => !busy && setReview(false)}><DialogTitle>Confirmar emissão</DialogTitle><DialogContent><ErrorBox error={error} /><Alert severity={setup.data?.environment === 'PRODUCAO' ? 'warning' : 'info'} sx={{ mb: 3 }}>{setup.data?.environment === 'PRODUCAO' ? 'Você está confirmando uma emissão em PRODUÇÃO, com validade fiscal.' : 'Você está confirmando uma emissão em HOMOLOGAÇÃO, sem validade fiscal.'}</Alert><Box className="field-grid"><FieldValue label="Prestador">{setup.data?.issuer.name}</FieldValue><FieldValue label="CNPJ do prestador">{setup.data?.issuer.cnpj}</FieldValue><FieldValue label="Serviço">{draft?.snapshot.defaults.values.variantName || form.model}</FieldValue><FieldValue label="Valor bruto">{money(draft?.amount || note?.amount)}</FieldValue>{draft && <><FieldValue label="Retenções calculadas">{money(draft.snapshot.totals.retained)}</FieldValue><FieldValue label="Líquido estimado">{money(draft.snapshot.totals.estimatedNet)}</FieldValue></>}</Box>{draft && <Typography variant="body2" sx={{ mt: 3 }}>{draft.snapshot.description}</Typography>}<Typography variant="body2" color="text.secondary" sx={{ mt: 2 }}>Os dados fiscais foram aplicados pelo servidor conforme o modelo do contador. A autorização depende do retorno do Fisco.</Typography></DialogContent><DialogActions sx={{ p: 3 }}><Button disabled={!!busy} onClick={() => setReview(false)}>Voltar</Button><Button variant="contained" disabled={!!busy || !setup.data?.enabled} onClick={issue}>{busy === 'issue' ? 'Transmitindo…' : 'Emitir nota'}</Button></DialogActions></Dialog>
    {sharing && note && <ShareNote note={note} company={setup.data?.issuer} onClose={() => setSharing(false)} />}
  </>;
}
