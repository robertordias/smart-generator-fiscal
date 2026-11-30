import { useEffect, useState } from 'react';
import { Alert, Box, Button, Checkbox, Chip, FormControlLabel, MenuItem, Paper, TextField, Typography } from '@mui/material';
import { useAuth, useResource, useWorkspace } from '../context';
import { today } from '../api';
import { ErrorBox, Loading, PageHeading } from '../components/Common';
import ApproximateTaxes from '../components/ApproximateTaxes';
import MunicipalityPicker from '../components/MunicipalityPicker';

export default function ClientAccess() {
  const { issuerId, setIssuerId, companies } = useWorkspace();
  return <><PageHeading title="Acesso do cliente" subtitle="Defina os modelos protegidos e autorize a emissão pela empresa." /><TextField select label="Empresa" value={issuerId} onChange={e => setIssuerId(e.target.value)} sx={{ mb: 3, maxWidth: 520 }}><MenuItem value="">Selecione uma empresa</MenuItem>{companies.data?.map(company => <MenuItem key={company.id} value={company.id}>{company.name}</MenuItem>)}</TextField>{issuerId ? <Configuration key={issuerId} issuerId={issuerId} /> : <Alert severity="info">Selecione a empresa para configurar a área simplificada e seus usuários.</Alert>}</>;
}
function Configuration({ issuerId }) {
  const { api } = useAuth();
  const link = useResource(`/issuers/${issuerId}/client-access/link`);
  const config = useResource(`/issuers/${issuerId}/client-access`);
  const services = useResource(`/issuers/${issuerId}/services?competence=${today()}`);
  const users = useResource(`/issuers/${issuerId}/client-access/users`);
  const [form, setForm] = useState({ version: 0, enabled: false, models: [] });
  const [user, setUser] = useState({ name: '', email: '', password: '' });
  const [busy, setBusy] = useState('');
  const [error, setError] = useState(null);
  const [notice, setNotice] = useState('');
  useEffect(() => { if (config.data) setForm(config.data); }, [config.data]);
  const names = [...new Set([...(services.data || []).map(s => s.values.variantName), ...form.models.map(m => m.variantName)])];
  function select(name, checked) { setForm(p => ({ ...p, models: checked ? [...p.models, { variantName: name, municipalServiceCode: '', serviceMunicipality: '', pisCofinsCst: null, approximation: { mode: '', simples: null, federal: null, state: null, municipal: null } }] : p.models.filter(m => m.variantName !== name) })); }
  function change(name, key, value) { setForm(p => ({ ...p, models: p.models.map(m => m.variantName === name ? { ...m, [key]: value } : m) })); }
  async function save(event) {
    event.preventDefault(); setBusy('settings'); setError(null); setNotice('');
    try { const saved = await api(`/issuers/${issuerId}/client-access`, { method: 'PUT', body: form }); setForm(saved); setNotice('Modelos e autorização salvos. Revisões ainda não transmitidas precisarão ser refeitas com a nova configuração.'); }
    catch (e) { setError(e); } finally { setBusy(''); }
  }
  async function createUser(event) {
    event.preventDefault(); setBusy('user'); setError(null); setNotice('');
    try { await api(`/issuers/${issuerId}/client-access/users`, { method: 'POST', body: user }); setUser({ name: '', email: '', password: '' }); users.reload(); setNotice('Acesso cadastrado. O cliente entra pelo endereço do sistema com o e-mail e a senha definidos.'); }
    catch (e) { setError(e); } finally { setBusy(''); }
  }
  if (config.loading || services.loading) return <Loading />;
  return <><ErrorBox error={error || config.error || services.error || users.error || link.error} />{notice && <Alert severity="success" sx={{ mb: 3 }}>{notice}</Alert>}
    <Paper variant="outlined" sx={{ p: 3, mb: 3 }}><Typography variant="h6" sx={{ mb: 2 }}>Link de acesso da empresa</Typography>{link.loading ? <Loading /> : link.data?.url ? <><TextField label="Link do cliente" value={link.data.url} slotProps={{ input: { readOnly: true } }} helperText="O link exige login por e-mail e senha de um cliente vinculado a esta empresa. Compartilhar o endereço não concede autorização." /><Button sx={{ mt: 2 }} variant="outlined" onClick={async () => { try { await navigator.clipboard.writeText(link.data.url); setNotice('Link copiado. Envie ao cliente pelo canal combinado.'); } catch { setNotice('Selecione e copie o endereço no campo Link do cliente.'); } }}>Copiar link do cliente</Button></> : <Alert severity="info">O endereço público ainda não foi configurado. Após hospedar o sistema com HTTPS, defina APP_PUBLIC_URL no servidor para disponibilizar o link externo.</Alert>}</Paper>
    <Paper component="form" onSubmit={save} variant="outlined" sx={{ p: 3, mb: 3 }}>
      <Typography variant="h6">Modelos de emissão</Typography><Typography variant="body2" color="text.secondary" sx={{ my: 2 }}>As alíquotas, retenções, CNAE, NBS e descrição vêm do padrão fiscal vigente na competência. O cliente informa apenas os dados comerciais. Série, certificado e procuração continuam em A1 e procurações.</Typography>
      <FormControlLabel label="Autorizar esta empresa a emitir pela área do cliente" control={<Checkbox checked={form.enabled} disabled={!!busy} onChange={e => setForm(p => ({ ...p, enabled: e.target.checked }))} />} />
      {!names.length && <Alert severity="info" sx={{ my: 2 }}>Cadastre primeiro um padrão fiscal para esta empresa.</Alert>}
      {names.map(name => { const model = form.models.find(m => m.variantName === name); const policy = services.data?.find(s => s.values.variantName === name); return <Paper variant="outlined" sx={{ p: 2, mt: 2 }} key={name}>
        <FormControlLabel label={`Disponibilizar modelo: ${name}`} control={<Checkbox checked={!!model} disabled={!!busy} onChange={e => select(name, e.target.checked)} />} />
        {policy && <Box sx={{ display: 'flex', gap: 1, my: 1, flexWrap: 'wrap' }}><Chip size="small" label={`Nacional: ${policy.values.nationalService}`} /><Chip size="small" label={`NBS: ${policy.values.nbs || '—'}`} /><Chip size="small" label={policy.values.issWithheld ? 'Com retenção de ISS' : 'Sem retenção de ISS'} /></Box>}
        {model && <Box className="form-stack" sx={{ mt: 2 }}>
          <TextField label={`Código municipal — ${name}`} helperText="Três dígitos quando aplicável, por exemplo 001. Separado do código nacional." value={model.municipalServiceCode} onChange={e => change(name, 'municipalServiceCode', e.target.value.replace(/\D/g, '').slice(0, 3))} slotProps={{ htmlInput: { pattern: '[0-9]{3}|' } }} />
          <MunicipalityPicker label={`Município da prestação — ${name}`} value={model.serviceMunicipality} onChange={value => change(name, 'serviceMunicipality', value)} helperText="Em branco: município do prestador. O cliente não altera esta configuração." />
          <TextField select label={`CST de PIS/COFINS — ${name}`} value={model.pisCofinsCst || ''} onChange={e => change(name, 'pisCofinsCst', e.target.value || null)}><MenuItem value="">Não informar</MenuItem>{['00','01','02','04','05','06','07','08','09','49','99'].map(c => <MenuItem key={c} value={c}>{c}</MenuItem>)}</TextField>
          <ApproximateTaxes mode={model.approximation.mode} onMode={mode => change(name, 'approximation', { ...model.approximation, mode })} values={Object.fromEntries(['simples','federal','state','municipal'].map(k => [k, model.approximation[k] ?? '']))} onValues={values => change(name, 'approximation', { mode: model.approximation.mode, ...Object.fromEntries(Object.entries(values).map(([k,v]) => [k,v === '' ? null : v])) })} />
        </Box>}
      </Paper>; })}
      <Button type="submit" variant="contained" disabled={!!busy || !!config.error || !!services.error} sx={{ mt: 3 }}>{busy === 'settings' ? 'Salvando…' : 'Salvar acesso e modelos'}</Button>
    </Paper>
    <Paper variant="outlined" sx={{ p: 3 }}><Typography variant="h6">Usuários desta empresa</Typography><Typography variant="body2" color="text.secondary" sx={{ my: 2 }}>O acesso fica restrito a esta empresa. Cadastre o e-mail do cliente e defina uma senha inicial, compartilhada por um canal combinado com ele.</Typography>
      {users.loading ? <Loading /> : users.data?.map(item => <Typography variant="body2" key={item.id} sx={{ mb: 1 }}>{item.name} · {item.email} · {item.active ? 'Ativo' : 'Inativo'}</Typography>)}
      <Box component="form" onSubmit={createUser} className="form-stack" sx={{ mt: 3 }}><TextField required label="Nome do cliente" value={user.name} onChange={e => setUser(p => ({ ...p, name: e.target.value }))} slotProps={{ htmlInput: { maxLength: 160 } }} /><TextField required label="E-mail de acesso do cliente" type="email" autoComplete="off" value={user.email} onChange={e => setUser(p => ({ ...p, email: e.target.value }))} slotProps={{ htmlInput: { maxLength: 100 } }} /><TextField required label="Senha inicial do cliente" type="password" autoComplete="new-password" helperText="Ao menos 8 caracteres; limite de 72 bytes." value={user.password} onChange={e => setUser(p => ({ ...p, password: e.target.value }))} slotProps={{ htmlInput: { minLength: 8, maxLength: 72 } }} /><Button type="submit" variant="outlined" disabled={!!busy}>{busy === 'user' ? 'Cadastrando…' : 'Cadastrar acesso do cliente'}</Button></Box>
    </Paper>
  </>;
}
