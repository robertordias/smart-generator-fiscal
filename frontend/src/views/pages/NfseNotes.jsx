import { useNoteDetailsController, useNotesController } from "../../controllers/NfseNotesController.js";
import { states } from "../../models/forms/NfseNotesState.js";
import { Alert, Box, Button, Chip, Dialog, DialogActions, DialogContent, DialogTitle, MenuItem, Paper, Table, TableBody, TableCell, TableContainer, TableHead, TablePagination, TableRow, TextField, Typography } from '@mui/material';
import AddRounded from '@mui/icons-material/AddRounded';
import RefreshRounded from '@mui/icons-material/RefreshRounded';
import { useWorkspace } from "../../contexts/index.js";
import { cnpj, date, money } from "../../utils/formatters.js";
import { EmptyState, ErrorBox, FieldValue, Loading, PageHeading } from "../components/Common.jsx";
import PrepareNfse from "../components/PrepareNfse.jsx";
import ShareNote from "../components/ShareNote.jsx";
function Status({
  value
}) {
  const [label, color] = states[value] || [value, 'default'];
  return <Chip size="small" label={label} color={color} variant="outlined" />;
}
export default function NfseNotes() {
  const {
    issuerId
  } = useWorkspace();
  return <Notes key={issuerId} />;
}
function Notes() {
  const {
    isManager,
    can,
    params,
    setParams,
    prepare,
    setPrepare,
    filters,
    setFilters,
    sharing,
    setSharing,
    filter,
    page,
    setPage,
    selected,
    setSelected,
    confirm,
    setConfirm,
    typed,
    setTyped,
    reasonCode,
    setReasonCode,
    reason,
    setReason,
    busy,
    error,
    notes,
    config,
    company,
    closePrepare,
    mutate,
    ask
  } = useNotesController();
  const actions = note => <Box sx={{
    display: 'flex',
    gap: 1,
    flexWrap: 'wrap'
  }}>
    <Button size="small" onClick={() => setSelected(note)}>Detalhes</Button>
    {can('fiscal:download') && note.accessKey && ['AUTHORIZED', 'CANCELLED', 'CANCELLING', 'CANCEL_UNKNOWN'].includes(note.status) && <Button size="small" onClick={() => setSharing(note)}>Compartilhar</Button>}
    {can('fiscal:read') && <Button size="small" disabled={!!busy} onClick={() => mutate(note, 'query')}>Consultar Fisco</Button>}
    {can('fiscal:issue') && (note.status === 'PREPARED' || note.status === 'UNKNOWN' && note.retryAllowed) && <Button size="small" variant="contained" disabled={!!busy} onClick={() => ask(note, 'transmit')}>{note.retryAllowed ? 'Reenviar mesma DPS' : 'Transmitir'}</Button>}
    {can('fiscal:cancel') && note.status === 'CANCEL_UNKNOWN' && note.retryAllowed && <Button size="small" color="error" disabled={!!busy} onClick={() => ask(note, 'retry-cancel')}>Reenviar pedido</Button>}{can('fiscal:cancel') && note.status === 'AUTHORIZED' && <Button size="small" color="error" disabled={!!busy} onClick={() => ask(note, 'cancel')}>Cancelar nota</Button>}
  </Box>;
  return <><PageHeading title="Notas fiscais de serviço" subtitle="DPS assinadas, respostas do Emissor Nacional e eventos de cancelamento." action={isManager && <Button variant="contained" startIcon={<AddRounded />} onClick={() => setPrepare(true)}>Preparar emissão</Button>} />
    <ErrorBox error={error || notes.error || config.error} onRetry={notes.reload} />
    {config.data && <Alert sx={{
      mb: 3
    }} severity={config.data.environment === 'PRODUCAO' ? 'warning' : 'info'}>Ambiente do servidor: <strong>{config.data.environment === 'PRODUCAO' ? 'PRODUÇÃO — documentos com efeitos fiscais' : 'HOMOLOGAÇÃO — sem validade fiscal'}</strong>. A assinatura da DPS não equivale a autorização de NFS-e.</Alert>}
    <Paper variant="outlined" className="filter-bar"><TextField label="Buscar nota" placeholder="Empresa, CNPJ, número ou chave" value={filters.search} onChange={e => filter('search', e.target.value)} slotProps={{
        htmlInput: {
          maxLength: 100
        }
      }} /><TextField select slotProps={{
        inputLabel: {
          shrink: true
        },
        select: {
          displayEmpty: true
        }
      }} label="Situação da nota" value={filters.status} onChange={e => filter('status', e.target.value)}><MenuItem value="">Todas</MenuItem>{Object.entries(states).map(([value, [label]]) => <MenuItem key={value} value={value}>{label}</MenuItem>)}</TextField><TextField select slotProps={{
        inputLabel: {
          shrink: true
        },
        select: {
          displayEmpty: true
        }
      }} label="Ambiente das notas" value={filters.environment} onChange={e => filter('environment', e.target.value)}><MenuItem value="">Todos</MenuItem><MenuItem value="PRODUCAO">Produção</MenuItem><MenuItem value="HOMOLOGACAO">Homologação</MenuItem></TextField><TextField label="Competência inicial" type="date" value={filters.from} onChange={e => filter('from', e.target.value)} slotProps={{
        inputLabel: {
          shrink: true
        }
      }} /><TextField label="Competência final" type="date" value={filters.to} onChange={e => filter('to', e.target.value)} slotProps={{
        inputLabel: {
          shrink: true
        }
      }} /><Button onClick={() => {
        setFilters({
          status: '',
          environment: '',
          from: '',
          to: '',
          search: ''
        });
        setPage(0);
      }}>Limpar filtros</Button></Paper>
    <Paper variant="outlined"><div className="panel-header"><div><Typography variant="h6">Emissões nacionais</Typography><Typography variant="body2" color="text.secondary">{notes.data?.total || 0} documentos encontrados · filtros aplicados no servidor</Typography></div><Button startIcon={<RefreshRounded />} onClick={notes.reload} disabled={notes.loading}>Atualizar</Button></div>
      {notes.loading ? <Loading /> : !notes.data?.items.length ? <EmptyState title="Nenhuma emissão preparada" description="Cadastre o A1 e a procuração, configure o enquadramento e prepare uma DPS a partir de um rascunho." action={isManager && <Button variant="outlined" onClick={() => setPrepare(true)}>Preparar primeira emissão</Button>} /> : <><TableContainer><Table aria-label="Emissões de NFS-e"><TableHead><TableRow><TableCell>Empresa / competência</TableCell><TableCell>DPS / ambiente</TableCell><TableCell>Valor</TableCell><TableCell>Situação</TableCell><TableCell>Ações</TableCell></TableRow></TableHead><TableBody>{notes.data.items.map(n => <TableRow key={n.id}><TableCell><Typography variant="body2" fontWeight={600}>{company(n.issuerId)?.name}</Typography><Typography variant="caption" color="text.secondary">{date(n.competence)}</Typography></TableCell><TableCell><Typography variant="body2">{n.series} / {n.dpsNumber}</Typography><Typography variant="caption" color={n.environment === 'PRODUCAO' ? 'error' : 'text.secondary'}>{n.environment === 'PRODUCAO' ? 'Produção' : 'Homologação'}</Typography></TableCell><TableCell sx={{
                  whiteSpace: 'nowrap'
                }}>{money(n.amount)}</TableCell><TableCell><Status value={n.status} /></TableCell><TableCell>{actions(n)}</TableCell></TableRow>)}</TableBody></Table></TableContainer><TablePagination component="div" count={notes.data.total} page={page} rowsPerPage={10} rowsPerPageOptions={[10]} onPageChange={(_, value) => setPage(value)} labelRowsPerPage="Por página" labelDisplayedRows={({
          from,
          to,
          count
        }) => `${from}–${to} de ${count}`} /></>}
    </Paper>
    {sharing && <ShareNote note={sharing} company={company(sharing.issuerId)} onClose={() => setSharing(null)} />}
    {prepare && <PrepareNfse initialDraftId={params.get('draft') || ''} onClose={closePrepare} onPrepared={note => {
      closePrepare();
      notes.reload();
      setSelected(note);
    }} />}
    {selected && <NoteDetails key={`${selected.id}-${selected.status}`} note={selected} onClose={() => setSelected(null)} company={company(selected.issuerId)} onQuery={() => mutate(selected, 'query')} onTransmit={() => ask(selected, 'transmit')} onCancel={() => ask(selected, 'cancel')} onRetryCancel={() => ask(selected, 'retry-cancel')} onReview={() => {
      setParams({
        draft: selected.draftId
      });
      setSelected(null);
      setPrepare(true);
    }} busy={!!busy} />}
    <Dialog open={!!confirm} onClose={() => !busy && setConfirm(null)} fullWidth maxWidth="sm"><form onSubmit={event => {
        event.preventDefault();
        mutate(confirm.note, confirm.operation, {
          confirmIssuerTaxId: typed,
          ...(confirm.operation === 'cancel' ? {
            reasonCode,
            reason
          } : {})
        });
      }}><DialogTitle>{confirm?.operation?.includes('cancel') ? 'Solicitar cancelamento' : 'Confirmar transmissão'}</DialogTitle><DialogContent>{confirm && <><ErrorBox error={error} /><Alert severity={confirm.note.environment === 'PRODUCAO' ? 'warning' : 'info'} sx={{
              mb: 3
            }}>{confirm.note.environment === 'PRODUCAO' ? 'Esta ação será enviada ao ambiente de PRODUÇÃO.' : 'Esta ação será enviada à HOMOLOGAÇÃO, sem validade fiscal.'} {confirm.operation.includes('cancel') ? 'O cancelamento só será efetivo após o evento ser aceito pelo Fisco.' : 'O contador atuará como procurador do cliente identificado abaixo.'}</Alert><FieldValue label="Emitente">{company(confirm.note.issuerId)?.name} · {cnpj(company(confirm.note.issuerId)?.cnpj)}</FieldValue><Typography variant="body2" sx={{
              my: 2
            }}>Valor: {money(confirm.note.amount)} · Competência: {date(confirm.note.competence)}</Typography>{confirm.operation === 'cancel' && <div className="form-stack" style={{
              marginBottom: 24
            }}><TextField select label="Motivo do cancelamento" value={reasonCode} onChange={e => setReasonCode(e.target.value)}><MenuItem value="1">Erro na emissão</MenuItem><MenuItem value="2">Serviço não prestado</MenuItem><MenuItem value="9">Outros</MenuItem></TextField><TextField required multiline minRows={3} label="Justificativa do cancelamento" value={reason} onChange={e => setReason(e.target.value)} slotProps={{
                htmlInput: {
                  minLength: 15,
                  maxLength: 255
                }
              }} /></div>}<TextField required label="Digite o CNPJ do emitente para confirmar" value={typed} onChange={e => setTyped(e.target.value.replace(/\D/g, '').slice(0, 14))} slotProps={{
              htmlInput: {
                pattern: '[0-9]{14}',
                inputMode: 'numeric'
              }
            }} /></>}</DialogContent><DialogActions sx={{
          p: 3
        }}><Button onClick={() => setConfirm(null)} disabled={!!busy}>Voltar</Button><Button type="submit" variant="contained" disabled={!!busy || typed !== company(confirm?.note.issuerId)?.cnpj}>{busy ? 'Aguardando resposta…' : confirm?.operation?.includes('cancel') ? 'Enviar pedido de cancelamento' : 'Assinar e transmitir'}</Button></DialogActions></form></Dialog>
  </>;
}
function NoteDetails({
  note,
  company,
  onClose,
  onQuery,
  onTransmit,
  onCancel,
  onRetryCancel,
  onReview,
  busy
}) {
  const {
    isManager,
    can,
    history,
    error,
    download
  } = useNoteDetailsController({
    note,
    company,
    onClose,
    onQuery,
    onTransmit,
    onCancel,
    onRetryCancel,
    onReview,
    busy
  });
  return <Dialog open onClose={onClose} fullWidth maxWidth="md"><DialogTitle>Documento nacional <Status value={note.status} /></DialogTitle><DialogContent><ErrorBox error={error} /><Typography variant="body2" color="text.secondary" sx={{
        mb: 3
      }}>{company?.name} · {note.environment === 'PRODUCAO' ? 'Produção' : 'Homologação (sem validade fiscal)'}</Typography>{note.lastMessage && <Alert severity={note.status === 'REJECTED' ? 'error' : note.status === 'AUTHORIZED' ? 'success' : 'info'} sx={{
        mb: 3
      }}>{note.lastMessage} {note.lastCode && `(${note.lastCode})`}</Alert>}<div className="field-grid"><FieldValue label="Valor">{money(note.amount)}</FieldValue><FieldValue label="Competência">{date(note.competence)}</FieldValue><FieldValue label="Identificação DPS">{note.dpsId}</FieldValue><FieldValue label="Número oficial NFS-e">{note.officialNumber}</FieldValue><FieldValue label="Chave de acesso">{note.accessKey}</FieldValue><FieldValue label="Série / número DPS">{note.series} / {note.dpsNumber}</FieldValue></div><Box sx={{
        display: 'flex',
        flexWrap: 'wrap',
        gap: 1,
        my: 3
      }}>{can('fiscal:download') && <Button variant="outlined" onClick={() => download('dps')}>Baixar DPS assinada</Button>}{can('fiscal:download') && note.officialNumber && <Button variant="outlined" onClick={() => download('xml')}>Baixar XML NFS-e</Button>}{can('fiscal:download') && note.status === 'CANCELLED' && <Button variant="outlined" onClick={() => download('event')}>Baixar evento</Button>}{note.consultationUrl && <Button component="a" href={note.consultationUrl} target="_blank" rel="noopener noreferrer">DANFSe / consulta no portal oficial</Button>}</Box><Typography variant="caption" color="text.secondary">A antiga API de geração de DANFSe foi descontinuada. O acesso ao PDF é feito pelo portal oficial. A DPS assinada ainda não é a NFS-e autorizada.</Typography><Typography variant="h6" sx={{
        mt: 3,
        mb: 2
      }}>Histórico da operação</Typography><ErrorBox error={history.error} onRetry={history.reload} />{history.loading ? <Loading /> : history.data?.map((event, index) => <Paper variant="outlined" sx={{
        p: 2,
        mb: 1
      }} key={index}><Typography variant="body2" fontWeight={600}>{event.OPERATION} · {event.OUTCOME}</Typography><Typography variant="body2" color="text.secondary">{event.MESSAGE}</Typography><Typography variant="caption" color="text.secondary">{event.ACTOR} · {new Date(event.OCCURRED_AT).toLocaleString('pt-BR')}</Typography></Paper>)}</DialogContent><DialogActions sx={{
      p: 3,
      flexWrap: 'wrap',
      gap: 1
    }}><Button onClick={onClose}>Fechar</Button>{isManager && can('fiscal:create') && note.status === 'REJECTED' && note.draftId && <Button variant="contained" onClick={onReview} disabled={busy}>Revisar DPS</Button>}{can('fiscal:read') && <Button onClick={onQuery} disabled={busy}>Consultar Fisco</Button>}{can('fiscal:issue') && (note.status === 'PREPARED' || note.status === 'UNKNOWN' && note.retryAllowed) && <Button variant="contained" onClick={onTransmit} disabled={busy}>{note.retryAllowed ? 'Reenviar mesma DPS' : 'Transmitir'}</Button>}{can('fiscal:cancel') && note.status === 'CANCEL_UNKNOWN' && note.retryAllowed && <Button color="error" onClick={onRetryCancel} disabled={busy}>Reenviar pedido</Button>}{can('fiscal:cancel') && note.status === 'AUTHORIZED' && <Button color="error" onClick={onCancel} disabled={busy}>Cancelar nota</Button>}</DialogActions></Dialog>;
}
