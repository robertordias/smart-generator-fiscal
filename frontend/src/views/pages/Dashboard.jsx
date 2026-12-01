import CalendarMonthOutlined from '@mui/icons-material/CalendarMonthOutlined';
import { useDashboardController } from "../../controllers/DashboardController.js";
import { Link } from 'react-router-dom';
import { Alert, Button, Chip, MenuItem, Paper, Stack, TextField, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, Typography } from '@mui/material';
import AddRounded from '@mui/icons-material/AddRounded';
import ArrowForwardRounded from '@mui/icons-material/ArrowForwardRounded';
import BusinessOutlined from '@mui/icons-material/BusinessOutlined';
import DescriptionOutlined from '@mui/icons-material/DescriptionOutlined';
import AccountBalanceWalletOutlined from '@mui/icons-material/AccountBalanceWalletOutlined';
import TuneOutlined from '@mui/icons-material/TuneOutlined';
import { date, money, today } from "../../utils/formatters.js";
import { DraftBadge, DraftDetails, EmptyState, ErrorBox, Loading, PageHeading } from "../components/Common.jsx";
export default function Dashboard() {
  const {
    user,
    companies,
    isManager,
    environment,
    setEnvironment,
    referenceDate,
    setReferenceDate,
    operation,
    summary,
    recent,
    selected,
    setSelected,
    name,
    metrics: metricData
  } = useDashboardController();
  const metricIcons = {
    BusinessOutlined,
    DescriptionOutlined,
    AccountBalanceWalletOutlined,
    CalendarMonthOutlined
  };
  const metrics = metricData.map(metric => ({
    ...metric,
    icon: metricIcons[metric.icon]
  }));
  return <><PageHeading title="Visão geral" subtitle={`Olá, ${user.name || user.username}. Uma visão clara da operação do seu escritório.`} action={<Button variant="contained" component={Link} to="/nova-nota" startIcon={<AddRounded />}>Nova nota</Button>} /><Paper variant="outlined" className="filter-bar"><TextField select label="Ambiente do painel" value={environment} onChange={e => setEnvironment(e.target.value)}><MenuItem value="PRODUCAO">Produção</MenuItem><MenuItem value="HOMOLOGACAO">Homologação</MenuItem></TextField><TextField label="Data de referência" type="date" value={referenceDate} onChange={e => setReferenceDate(e.target.value || today())} slotProps={{
        inputLabel: {
          shrink: true
        }
      }} /><Button component={Link} to="/notas-fiscais">Consultar notas</Button>{isManager && <Button component={Link} to="/contabil">Exportar XMLs</Button>}</Paper>
    {environment === 'HOMOLOGACAO' && <Alert severity="info" sx={{
      mb: 2
    }}>Valores de testes em homologação, sem validade fiscal.</Alert>}
    <ErrorBox error={operation.error || summary.error || companies.error} onRetry={() => {
      operation.reload();
      summary.reload();
      companies.reload();
    }} />
    <div className="metrics-grid">{metrics.map(({
        label,
        value,
        note,
        icon: Icon
      }) => <Paper component="section" aria-label={label} variant="outlined" className="metric-card" key={label}><div className="metric-label"><Typography variant="body2" color="text.secondary">{label}</Typography><Icon sx={{
            fontSize: 19,
            color: '#a78a4e'
          }} /></div><Typography variant="h4" sx={{
          mt: 2,
          mb: 1,
          fontSize: {
            xs: '1.65rem',
            xl: '1.9rem'
          }
        }}>{value}</Typography><Typography variant="caption" color="text.secondary">{note}</Typography></Paper>)}</div>
    <Typography variant="caption" color="text.secondary" display="block" sx={{
      mb: 2
    }}>Valores por data de confirmação da autorização, no horário de São Paulo. Notas em cancelamento continuam nos totais até o evento ser confirmado. Em registros anteriores à atualização, a data é aproximada pela criação do documento.</Typography>
    <Stack direction="row" gap={1} flexWrap="wrap" sx={{
      mb: 3
    }}><Chip label={`${summary.data?.companies || 0} empresas`} /><Chip label={`${summary.data?.drafts || 0} rascunhos`} /><Chip component={Link} to="/notas-fiscais?status=REJECTED" clickable color={operation.data?.rejected ? 'error' : 'default'} variant="outlined" label={`${operation.data?.rejected || 0} rejeitadas`} /><Chip label={`${operation.data?.cancelled || 0} notas do mês canceladas`} /></Stack>
    {!!(operation.data?.expiringCertificates || operation.data?.expiredCertificates) && <Alert severity="warning" sx={{
      mb: 3
    }} action={isManager && <Button component={Link} to="/certificados" color="inherit">Ver certificados</Button>}>{operation.data.expiredCertificates} certificados vencidos e {operation.data.expiringCertificates} vencendo nos próximos 30 dias.</Alert>}
    <div className="dashboard-lower"><Paper variant="outlined" className="recent-panel"><div className="panel-header"><div><Typography variant="h6">Últimos rascunhos</Typography><Typography variant="body2" color="text.secondary">Documentos preparados pelo seu escritório</Typography></div><Button component={Link} to="/rascunhos" size="small" endIcon={<ArrowForwardRounded />}>Ver todos</Button></div><ErrorBox error={recent.error} onRetry={recent.reload} />{recent.loading ? <Loading /> : !recent.data?.items.length ? <EmptyState title="Tudo pronto para começar" description="Cadastre uma empresa, defina os padrões fiscais e prepare seu primeiro rascunho." action={<Button component={Link} to={companies.data?.length ? '/nova-nota' : '/empresas'} variant="outlined" startIcon={<AddRounded />}>{companies.data?.length ? 'Preparar rascunho' : 'Cadastrar empresa'}</Button>} /> : <TableContainer><Table aria-label="Últimos rascunhos"><TableHead><TableRow><TableCell>Empresa / competência</TableCell><TableCell>Valor</TableCell><TableCell>Situação</TableCell><TableCell align="right">Detalhes</TableCell></TableRow></TableHead><TableBody>{recent.data.items.map(d => <TableRow key={d.id} hover><TableCell><Typography variant="body2" fontWeight={600}>{name(d.issuerId)}</Typography><Typography variant="caption" color="text.secondary">{date(d.competence)}</Typography></TableCell><TableCell sx={{
                  whiteSpace: 'nowrap'
                }}>{money(d.amount)}</TableCell><TableCell><DraftBadge /></TableCell><TableCell align="right"><Button size="small" aria-label={`Ver rascunho de ${name(d.issuerId)}`} onClick={() => setSelected(d)}>Ver</Button></TableCell></TableRow>)}</TableBody></Table></TableContainer>}</Paper>
    <Paper variant="outlined" className="quick-panel"><Typography variant="overline" color="primary">FLUXO DO ESCRITÓRIO</Typography><Typography variant="h6" sx={{
          mt: .8,
          mb: 2
        }}>Do cadastro ao documento</Typography>{[{
          icon: BusinessOutlined,
          title: 'Organize as empresas',
          text: isManager ? 'Cadastre os emitentes da sua carteira.' : 'Consulte sua empresa vinculada.',
          to: '/empresas'
        }, {
          icon: TuneOutlined,
          title: 'Defina os padrões',
          text: 'Códigos, descrição e percentuais por emitente.',
          to: '/configuracoes-fiscais'
        }, {
          icon: DescriptionOutlined,
          title: 'Prepare o documento',
          text: 'Dados preenchidos, histórico preservado.',
          to: '/nova-nota'
        }, ...(isManager ? [{
          icon: AccountBalanceWalletOutlined,
          title: 'Feche o período',
          text: 'XMLs organizados por empresa e competência.',
          to: '/contabil'
        }] : [])].map(({
          icon: Icon,
          title,
          text,
          to
        }, i) => <Link className="quick-link" to={to} key={to}><div className="quick-icon"><Icon sx={{
              fontSize: 19
            }} /></div><div><strong>{title}</strong><span>{text}</span></div><ArrowForwardRounded sx={{
            fontSize: 17,
            color: '#a0a5ae'
          }} /></Link>)}<Alert severity="info" icon={false} sx={{
          mt: 2,
          bgcolor: '#f6f7f9',
          color: 'text.secondary'
        }}>Cadastre empresa, tomador e serviço. Prepare, revise e confirme a emissão. Ao fechar o período, exporte os XMLs pela área contábil.</Alert></Paper></div><DraftDetails draft={selected} onClose={() => setSelected(null)} issuerName={selected ? name(selected.issuerId) : ''} /></>;
}
