import { useFiscalSettingsController } from "../../controllers/FiscalSettingsController.js";
import { Link } from 'react-router-dom';
import { Alert, Box, Button, Checkbox, Chip, Dialog, DialogActions, DialogContent, DialogTitle, FormControlLabel, MenuItem, Paper, Snackbar, TextField, Typography } from '@mui/material';
import AddRounded from '@mui/icons-material/AddRounded';
import EditOutlined from '@mui/icons-material/EditOutlined';
import HistoryRounded from '@mui/icons-material/HistoryRounded';
import FiscalSetupDialog from "../components/FiscalSetupDialog.jsx";
import TuneOutlined from '@mui/icons-material/TuneOutlined';
import { date } from "../../utils/formatters.js";
import { rates } from "../../domain/fiscalConstants.js";
import { EmptyState, ErrorBox, FieldValue, Loading, PageHeading } from "../components/Common.jsx";
export default function FiscalSettings() {
  const {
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
  } = useFiscalSettingsController();
  return <><PageHeading title="Padrões fiscais" subtitle="Configure os dados uma vez. Reutilize em cada novo documento." action={isManager && <Button variant="contained" startIcon={<AddRounded />} onClick={() => start()} disabled={!issuerId || policy.loading || busy}>Nova configuração</Button>} /><Paper variant="outlined" className="filter-bar"><TextField select label="Emitente" value={issuerId} onChange={e => setIssuerId(e.target.value)} sx={{
        flex: 1
      }}><MenuItem value="">Selecione uma empresa</MenuItem>{companies.data?.map(c => <MenuItem key={c.id} value={c.id}>{c.name}</MenuItem>)}</TextField><TextField select label="Serviço / variação" value={variantName} onChange={e => setVariantName(e.target.value)} sx={{
        flex: 1
      }}>{(variantName === 'Padrão' || services.data?.some(s => s.values.variantName === 'Padrão')) && <MenuItem value="Padrão">Padrão</MenuItem>}{services.data?.filter(s => s.values.variantName !== 'Padrão').map(s => <MenuItem key={s.id} value={s.values.variantName}>{s.values.variantName} · {s.values.issWithheld ? 'com' : 'sem'} retenção</MenuItem>)}</TextField><TextField label="Consultar para a competência" type="date" value={competence} onChange={e => setCompetence(e.target.value)} slotProps={{
        inputLabel: {
          shrink: true
        }
      }} sx={{
        maxWidth: {
          sm: 260
        }
      }} /></Paper><ErrorBox error={companies.error || services.error} onRetry={() => {
      companies.reload();
      services.reload();
    }} />{issuerId && <Paper variant="outlined" sx={{
      p: 2,
      mb: 3
    }}><Typography variant="subtitle2">Variações do serviço</Typography><Typography variant="body2" color="text.secondary" sx={{
        mb: 2
      }}>Cadastre o mesmo código com nomes diferentes e escolha a retenção de ISS de cada variação.</Typography>{isManager && <Button variant="outlined" disabled={!policy.data || policy.loading || busy} onClick={() => start(true)}>Duplicar serviço com outra retenção</Button>}<Typography variant="caption" display="block" sx={{
        mt: 1
      }}>{services.data?.length || 0} variações vigentes nesta competência.</Typography></Paper>}
    {!issuerId ? <Paper variant="outlined"><EmptyState icon={<TuneOutlined />} title="Cada emitente, sua configuração" description="Selecione uma empresa para consultar seus padrões fiscais ou criar uma nova versão." action={!companies.data?.length && <Button component={Link} to="/empresas" variant="outlined">Ir para empresas</Button>} /></Paper> : policy.loading ? <Loading /> : <><ErrorBox error={policy.error?.status !== 422 ? policy.error : null} onRetry={policy.reload} />{policy.error?.status === 422 ? <Paper variant="outlined"><EmptyState icon={<TuneOutlined />} title="Nenhuma configuração nesta competência" description={isManager ? 'Crie uma configuração com início de vigência igual ou anterior à competência desejada.' : 'Solicite ao contador a configuração dos padrões fiscais para esta competência.'} action={isManager && <Button variant="contained" onClick={() => start()} disabled={busy}>Criar configuração fiscal</Button>} /></Paper> : policy.data && <Paper variant="outlined"><div className="panel-header"><div><Typography variant="h6">{selectedIssuer?.name}</Typography><Typography variant="body2" color="text.secondary">Configuração aplicada em {date(competence)}</Typography></div><Box sx={{
            display: 'flex',
            gap: 1,
            alignItems: 'center',
            flexWrap: 'wrap'
          }}>{isManager && <Button variant="outlined" startIcon={<EditOutlined />} onClick={edit} disabled={busy || policy.loading}>Editar configuração</Button>}<Chip label={`Versão ${policy.data.version}`} size="small" sx={{
              bgcolor: '#f5f0e4',
              color: 'primary.main'
            }} /></Box></div><div className="policy-content"><div className="field-grid"><FieldValue label="Serviço / variação">{policy.data.values.variantName || 'Padrão'}</FieldValue><FieldValue label="NBS">{policy.data.values.nbs || '—'}</FieldValue><FieldValue label="Início da vigência">{date(policy.data.values.effectiveFrom)}</FieldValue><FieldValue label="Código LC 116">{policy.data.values.lc116}</FieldValue><FieldValue label="Código de tributação nacional">{policy.data.values.nationalService}</FieldValue><FieldValue label="CNAE">{policy.data.values.cnae}</FieldValue></div><Box sx={{
            my: 3
          }}><FieldValue label="Descrição padrão do serviço">{policy.data.values.description}</FieldValue></Box><Typography variant="subtitle2" sx={{
            mb: 2
          }}>Percentuais de referência</Typography><div className="tax-grid">{rates.map(([key, label]) => <FieldValue label={label} key={key}>{policy.data.values[key]}%</FieldValue>)}</div><Typography variant="body2" color="text.secondary" sx={{
            mt: 2
          }}>ISS retido: {policy.data.values.issWithheld ? 'Sim' : 'Não'}</Typography></div></Paper>}</>}
    <div className="explanation-card"><HistoryRounded sx={{
        color: 'primary.main'
      }} /><div><Typography variant="subtitle2">O histórico sempre preservado.</Typography><Typography variant="body2" color="text.secondary">Uma nova configuração vale conforme sua data de vigência. Rascunhos já criados mantêm a cópia dos padrões utilizados, mesmo após uma alteração.</Typography></div></div>
    <Dialog open={open} onClose={() => !busy && setOpen(false)} fullWidth maxWidth="md"><form onSubmit={save}><DialogTitle>{editing ? 'Editar configuração fiscal' : 'Nova configuração fiscal'}<Typography variant="body2" color="text.secondary">{selectedIssuer?.name}</Typography></DialogTitle><DialogContent><ErrorBox error={error} /><Alert severity="info" sx={{
            mb: 2
          }} action={<Button disabled={busy} onClick={() => setRegistrationOpen(true)}>Configurar IM / CCM</Button>}>A inscrição municipal pertence ao cadastro do prestador. Use o botão ao lado para informar ou corrigir a IM/CCM desta empresa.</Alert>{editing && <Alert severity="info" sx={{
            mb: 2
          }}>Corrija os dados, incluindo o NBS. A alteração será usada em novos rascunhos conforme a vigência. Notas e rascunhos já criados mantêm os dados originais. Para uma mudança com nova vigência, use Nova configuração.</Alert>}<Alert severity="info" sx={{
            mb: 3
          }}>Informe percentuais definidos pelo contador. O preenchimento não determina sua aplicabilidade tributária.</Alert><div className="field-grid"><TextField required label="Nome do serviço / variação" value={form.variantName} onChange={e => change('variantName', e.target.value)} helperText="Ex.: Anexo III — sem retenção. O nome não altera o enquadramento." slotProps={{
              htmlInput: {
                maxLength: 120
              }
            }} disabled={busy} /><TextField label="Código NBS (9 dígitos)" value={form.nbs || ''} onChange={e => change('nbs', e.target.value.replace(/\D/g, '').slice(0, 9))} slotProps={{
              htmlInput: {
                pattern: '[0-9]{9}|',
                maxLength: 9
              }
            }} disabled={busy} /><TextField required label="Início da vigência" type="date" value={form.effectiveFrom} onChange={e => change('effectiveFrom', e.target.value)} slotProps={{
              inputLabel: {
                shrink: true
              }
            }} disabled={busy} /><TextField required label="Código LC 116" placeholder="01.01" value={form.lc116} onChange={e => change('lc116', e.target.value)} slotProps={{
              htmlInput: {
                pattern: '[0-9]{2}\\.[0-9]{2}',
                maxLength: 5
              }
            }} disabled={busy} /><TextField required label="Código de tributação nacional" value={form.nationalService} onChange={e => change('nationalService', e.target.value.replace(/\D/g, '').slice(0, 6))} helperText="6 dígitos. Distinto do código LC 116." slotProps={{
              htmlInput: {
                pattern: '[0-9]{6}',
                inputMode: 'numeric'
              }
            }} disabled={busy} /><TextField required label="CNAE" value={form.cnae} onChange={e => change('cnae', e.target.value.replace(/\D/g, '').slice(0, 7))} slotProps={{
              htmlInput: {
                pattern: '[0-9]{7}',
                inputMode: 'numeric'
              }
            }} disabled={busy} /></div><TextField required multiline minRows={3} label="Descrição padrão do serviço" value={form.description} onChange={e => change('description', e.target.value)} slotProps={{
            htmlInput: {
              maxLength: 2000
            }
          }} sx={{
            mt: 3
          }} disabled={busy} /><Typography variant="subtitle2" sx={{
            mt: 3,
            mb: 2
          }}>Percentuais de referência (%)</Typography><div className="tax-grid">{rates.map(([key, label]) => <TextField required key={key} label={`${label} (%)`} type="number" value={form[key]} onChange={e => change(key, e.target.value)} slotProps={{
              htmlInput: {
                min: 0,
                max: 100,
                step: .0001
              }
            }} disabled={busy} />)}</div><FormControlLabel control={<Checkbox checked={form.issWithheld} onChange={e => change('issWithheld', e.target.checked)} disabled={busy} />} label="ISS retido" sx={{
            mt: 1.5
          }} /><Typography variant="caption" display="block" color="text.secondary">Datas de início não podem se repetir para o mesmo emitente e nome de variação. O mesmo código pode ser cadastrado em várias variações.</Typography></DialogContent><DialogActions sx={{
          p: 3
        }}><Button color="secondary" onClick={() => setOpen(false)} disabled={busy}>Cancelar</Button><Button type="submit" variant="contained" disabled={busy}>{busy ? 'Salvando…' : editing ? 'Salvar alterações' : 'Salvar configuração'}</Button></DialogActions></form></Dialog>{registrationOpen && <FiscalSetupDialog issuerId={formIssuerId || issuerId} focusMunicipalRegistration onClose={() => setRegistrationOpen(false)} />}<Snackbar open={success} autoHideDuration={5000} onClose={() => setSuccess(false)}><Alert severity="success" onClose={() => setSuccess(false)}>Configuração salva. Notas e rascunhos anteriores foram preservados.</Alert></Snackbar></>;
}
