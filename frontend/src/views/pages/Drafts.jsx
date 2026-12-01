import { useWorkspace } from "../../contexts/index.js";
import { useDraftsController } from "../../controllers/DraftsController.js";
import { Link } from 'react-router-dom';
import { Alert, Button, Paper, Table, TableBody, TableCell, TableContainer, TableHead, TablePagination, TableRow, TextField, Typography } from '@mui/material';
import AddRounded from '@mui/icons-material/AddRounded';
import ArrowOutwardRounded from '@mui/icons-material/ArrowOutwardRounded';
import { date, money } from "../../utils/formatters.js";
import { DraftBadge, DraftDetails, EmptyState, ErrorBox, Loading, PageHeading } from "../components/Common.jsx";
export default function Drafts() {
  const {
    issuerId,
    companies,
    isManager
  } = useWorkspace();
  // Remount the paginated view when the global company scope changes.
  return <DraftList key={issuerId} issuerId={issuerId} companies={companies} isManager={isManager} />;
}
function DraftList({
  issuerId,
  companies,
  isManager
}) {
  const {
    from,
    setFrom,
    to,
    setTo,
    page,
    setPage,
    size,
    setSize,
    selected,
    setSelected,
    invalid,
    drafts,
    name
  } = useDraftsController({
    issuerId,
    companies,
    isManager
  });
  return <><PageHeading title="Rascunhos" subtitle="Consulte os documentos e os padrões fiscais utilizados em cada preparação." action={<Button component={Link} to="/nova-nota" variant="contained" startIcon={<AddRounded />}>Novo rascunho</Button>} /><Paper variant="outlined" className="filter-bar"><div style={{
        flex: 1
      }}><Typography variant="subtitle2">Filtrar por competência</Typography><Typography variant="body2" color="text.secondary">{issuerId ? name(issuerId) : 'Todas as empresas autorizadas'}</Typography></div><TextField type="date" label="De" value={from} onChange={e => {
        setFrom(e.target.value);
        setPage(0);
      }} slotProps={{
        inputLabel: {
          shrink: true
        }
      }} sx={{
        maxWidth: {
          sm: 190
        }
      }} /><TextField type="date" label="Até" value={to} onChange={e => {
        setTo(e.target.value);
        setPage(0);
      }} slotProps={{
        inputLabel: {
          shrink: true
        }
      }} sx={{
        maxWidth: {
          sm: 190
        }
      }} />{(from || to) && <Button color="secondary" onClick={() => {
        setFrom('');
        setTo('');
        setPage(0);
      }}>Limpar</Button>}</Paper>{invalid && <Alert severity="warning" sx={{
      mb: 2
    }}>A data inicial deve ser anterior ou igual à data final.</Alert>}<ErrorBox error={drafts.error || companies.error} onRetry={() => {
      drafts.reload();
      companies.reload();
    }} /><Paper variant="outlined"><div className="panel-header"><div><Typography variant="h6">Documentos preparados</Typography><Typography variant="body2" color="text.secondary">{drafts.data?.total ?? 0} registros encontrados</Typography></div><DraftBadge /></div>{drafts.loading ? <Loading /> : !drafts.data?.items.length ? <EmptyState title="Nenhum rascunho encontrado" description={from || to ? 'Ajuste o período para consultar outras competências.' : 'Prepare um documento para acompanhar seu histórico por aqui.'} action={!from && !to && <Button component={Link} to="/nova-nota" variant="outlined" startIcon={<AddRounded />}>Preparar primeiro rascunho</Button>} /> : <><TableContainer><Table aria-label="Rascunhos preparados"><TableHead><TableRow><TableCell>Empresa</TableCell><TableCell>Competência</TableCell><TableCell>Valor do serviço</TableCell><TableCell>Padrão fiscal</TableCell><TableCell>Situação</TableCell><TableCell align="right">Documento</TableCell></TableRow></TableHead><TableBody>{drafts.data.items.map(draft => <TableRow key={draft.id} hover><TableCell><Typography variant="body2" fontWeight={600}>{name(draft.issuerId)}</Typography><Typography variant="caption" color="text.secondary">{draft.id.slice(0, 8).toUpperCase()}</Typography></TableCell><TableCell sx={{
                  whiteSpace: 'nowrap'
                }}>{date(draft.competence)}</TableCell><TableCell sx={{
                  whiteSpace: 'nowrap'
                }}>{money(draft.amount)}</TableCell><TableCell>Versão {draft.snapshot.defaults.version}</TableCell><TableCell><DraftBadge /></TableCell><TableCell align="right"><Button size="small" endIcon={<ArrowOutwardRounded />} onClick={() => setSelected(draft)}>Detalhes</Button>{isManager && <Button size="small" component={Link} to={`/notas-fiscais?draft=${draft.id}`}>Emitir</Button>}</TableCell></TableRow>)}</TableBody></Table></TableContainer><TablePagination component="div" count={drafts.data.total} page={page} onPageChange={(_, value) => setPage(value)} rowsPerPage={size} rowsPerPageOptions={[10, 25, 50]} onRowsPerPageChange={e => {
          setSize(Number(e.target.value));
          setPage(0);
        }} labelRowsPerPage="Por página" labelDisplayedRows={({
          from,
          to,
          count
        }) => `${from}–${to} de ${count}`} getItemAriaLabel={type => ({
          next: 'Próxima página',
          previous: 'Página anterior',
          first: 'Primeira página',
          last: 'Última página'
        })[type]} /></>}</Paper><Alert severity="info" icon={false} sx={{
      mt: 2,
      color: 'text.secondary',
      bgcolor: '#eef0f3'
    }}>Os registros desta tela são rascunhos. Acompanhe transmissão, XML autorizado e cancelamento na tela Notas fiscais.</Alert><DraftDetails draft={selected} onClose={() => setSelected(null)} issuerName={selected ? name(selected.issuerId) : ''} /></>;
}
