import { lazy, Suspense, useState } from "react";
import { Loading } from "../components/Common.jsx";
import { useWorkspaceController } from "../../controllers/WorkspaceController.js";
import { Brand } from "../components/Brand.jsx";
import { Navigate, NavLink, Route, Routes, useLocation, useParams } from 'react-router-dom';
import { Alert, Button, Chip, Divider, Drawer, IconButton, MenuItem, TextField, Typography } from '@mui/material';
import DashboardOutlined from '@mui/icons-material/DashboardOutlined';
import BusinessOutlined from '@mui/icons-material/BusinessOutlined';
import TuneOutlined from '@mui/icons-material/TuneOutlined';
import NoteAddOutlined from '@mui/icons-material/NoteAddOutlined';
import DescriptionOutlined from '@mui/icons-material/DescriptionOutlined';
import LogoutRounded from '@mui/icons-material/LogoutRounded';
import MenuRounded from '@mui/icons-material/MenuRounded';
import ShieldOutlined from '@mui/icons-material/ShieldOutlined';
import ArrowOutwardRounded from '@mui/icons-material/ArrowOutwardRounded';
import { useAuth, WorkspaceContext } from "../../contexts/index.js";
import AccountMenu from "../components/AccountMenu.jsx";
const ClientIssue = lazy(() => import("../pages/ClientIssue.jsx"));
const ClientAccess = lazy(() => import("../pages/ClientAccess.jsx"));
const Dashboard = lazy(() => import("../pages/Dashboard.jsx"));
const Companies = lazy(() => import("../pages/Companies.jsx"));
const Recipients = lazy(() => import("../pages/Recipients.jsx"));
const Accounting = lazy(() => import("../pages/Accounting.jsx"));
import FolderZipOutlined from '@mui/icons-material/FolderZipOutlined';
import PeopleOutlineRounded from '@mui/icons-material/PeopleOutlineRounded';
const FiscalSettings = lazy(() => import("../pages/FiscalSettings.jsx"));
const NewDraft = lazy(() => import("../pages/NewDraft.jsx"));
const Drafts = lazy(() => import("../pages/Drafts.jsx"));
const FiscalCredentials = lazy(() => import("../pages/FiscalCredentials.jsx"));
const NfseNotes = lazy(() => import("../pages/NfseNotes.jsx"));
import VerifiedUserOutlined from '@mui/icons-material/VerifiedUserOutlined';
import ReceiptLongOutlined from '@mui/icons-material/ReceiptLongOutlined';
const navigation = [{
  path: '/',
  label: 'Visão geral',
  icon: DashboardOutlined
}, {
  permission: 'company:manage',
  path: '/empresas',
  label: 'Empresas',
  icon: BusinessOutlined
}, {
  path: '/tomadores',
  label: 'Tomadores',
  icon: PeopleOutlineRounded
}, {
  permission: 'company:manage',
  path: '/configuracoes-fiscais',
  label: 'Padrões fiscais',
  icon: TuneOutlined
}, {
  permission: 'fiscal:create',
  path: '/nova-nota',
  label: 'Nova nota',
  icon: NoteAddOutlined
}, {
  path: '/rascunhos',
  label: 'Rascunhos',
  icon: DescriptionOutlined
}, {
  path: '/notas-fiscais',
  label: 'Notas fiscais',
  icon: ReceiptLongOutlined
}, {
  permission: 'fiscal:download',
  path: '/contabil',
  label: 'Contábil · XML',
  icon: FolderZipOutlined,
  managerOnly: true
}, {
  permission: 'user:manage',
  path: '/acesso-cliente',
  label: 'Acesso do cliente',
  icon: PeopleOutlineRounded,
  managerOnly: true
}, {
  permission: 'certificate:manage',
  path: '/certificados',
  label: 'A1 e procurações',
  icon: VerifiedUserOutlined
}];
export default function Workspace() {
  const {
    user,
    loggingOut,
    can,
    logoutError,
    handleLogout,
    companies,
    issuerId,
    companyError,
    changeCompany,
    selectedIssuer
  } = useWorkspaceController();
  const [mobile, setMobile] = useState(false);
  const location = useLocation();
  const visibleNavigation = user.role === 'GESTOR' ? navigation : [{
    path: '/',
    label: 'Emitir nota',
    icon: NoteAddOutlined
  }, {
    path: '/notas-fiscais',
    label: 'Minhas notas',
    icon: ReceiptLongOutlined
  }];
  const title = visibleNavigation.find(item => item.path === location.pathname)?.label || 'Visão geral';
  const sidebar = <div className="sidebar-content"><Brand /><div className="workspace-label"><span className="workspace-avatar">EC</span><div><strong>Escritório contábil</strong><span>Seu espaço de trabalho</span></div></div><Typography variant="overline" className="nav-label">PRINCIPAL</Typography><nav aria-label="Navegação principal">{visibleNavigation.filter(item => (!item.managerOnly || user.role === 'GESTOR') && (!item.permission || can(item.permission))).map(({
        path,
        label,
        icon: Icon
      }) => <NavLink key={path} end={path === '/'} to={path} onClick={() => setMobile(false)} className={({
        isActive
      }) => `nav-item ${isActive ? 'active' : ''}`}><Icon sx={{
          fontSize: 21
        }} /><span>{label}</span>{path === '/nova-nota' && <span className="nav-plus">+</span>}</NavLink>)}</nav><div className="sidebar-bottom"><div className="sidebar-help"><ShieldOutlined sx={{
          color: 'primary.main',
          fontSize: 23
        }} /><Typography variant="subtitle2" sx={{
          mt: 1
        }}>Uma base para crescer.</Typography><Typography variant="body2" color="text.secondary" sx={{
          mt: .6,
          fontSize: '.75rem'
        }}>Organize seus emitentes e prepare documentos com os padrões do seu escritório.</Typography></div><Divider sx={{
        mt: 2,
        mb: 1
      }} /><Button fullWidth color="secondary" startIcon={<LogoutRounded />} onClick={handleLogout} disabled={loggingOut} sx={{
        justifyContent: 'flex-start'
      }}>Sair da conta</Button></div></div>;
  return <WorkspaceContext.Provider value={{
    companies,
    issuerId,
    setIssuerId: changeCompany,
    selectedIssuer,
    isManager: can('company:manage'),
    can
  }}>
    <div className="app-shell"><aside className="sidebar">{sidebar}</aside><Drawer open={mobile} onClose={() => setMobile(false)} sx={{
        '& .MuiDrawer-paper': {
          width: 264
        }
      }}>{sidebar}</Drawer><div className="main-shell"><header className="topbar"><div className="breadcrumb"><IconButton className="mobile-menu" aria-label="Abrir menu" onClick={() => setMobile(true)}><MenuRounded /></IconButton><Typography variant="body2" color="text.secondary" className="breadcrumb-root">Meu escritório</Typography><span className="breadcrumb-slash">/</span><Typography variant="body2" fontWeight={600}>{title}</Typography></div><div className="header-actions"><TextField select size="small" label="Empresa ativa" slotProps={{
              inputLabel: {
                shrink: true
              },
              select: {
                displayEmpty: true
              }
            }} value={issuerId} onChange={e => changeCompany(e.target.value)} sx={{
              minWidth: {
                xs: 135,
                sm: 220
              },
              maxWidth: 290
            }}>{(user.allCompanies ?? user.role === 'GESTOR') && <MenuItem value="">Todas as empresas</MenuItem>}{companies.data?.map(company => <MenuItem key={company.id} value={company.id}>{company.name}</MenuItem>)}</TextField><Divider orientation="vertical" flexItem sx={{
              mx: .5
            }} /><AccountMenu user={user} onLogout={handleLogout} loggingOut={loggingOut} /></div></header>
      <main className="page-content" id="conteudo">{companyError && <Alert severity="error" sx={{
            mb: 2
          }}>{companyError}</Alert>}{logoutError && <Alert severity="error" sx={{
            mb: 2
          }}>Não foi possível encerrar a sessão: {logoutError}</Alert>}<Suspense fallback={<Loading />}><Routes>{user.role === 'GESTOR' ? <><Route path="/" element={<Dashboard />} /><Route path="/acesso-cliente" element={can('user:manage') ? <ClientAccess /> : <Alert severity="warning">Acesso não autorizado.</Alert>} /><Route path="/empresas" element={can('company:manage') ? <Companies /> : <Alert severity="warning">Acesso não autorizado.</Alert>} /><Route path="/tomadores" element={<Recipients />} /><Route path="/configuracoes-fiscais" element={can('company:manage') ? <FiscalSettings /> : <Alert severity="warning">Acesso não autorizado.</Alert>} /><Route path="/nova-nota" element={can('fiscal:create') ? <NewDraft /> : <Alert severity="warning">Acesso não autorizado.</Alert>} /><Route path="/rascunhos" element={<Drafts />} /><Route path="/notas-fiscais" element={<NfseNotes />} /><Route path="/contabil" element={can('fiscal:download') ? <Accounting /> : <Alert severity="warning">Acesso não autorizado.</Alert>} /><Route path="/certificados" element={can('certificate:manage') ? <FiscalCredentials /> : <Alert severity="warning">Acesso não autorizado.</Alert>} /><Route path="*" element={<Navigate to="/" replace />} /></> : <><Route path="/" element={can('fiscal:create') ? <ClientIssue /> : <NfseNotes />} /><Route path="/cliente/:issuerId" element={<ClientEntry />} /><Route path="/notas-fiscais" element={<NfseNotes />} /><Route path="*" element={<Navigate to="/" replace />} /></>}</Routes></Suspense><footer className="page-footer"><Typography variant="caption">SA Trindade <span>·</span> Gestão com clareza.</Typography><Chip icon={<ArrowOutwardRounded sx={{
              fontSize: '14px !important'
            }} />} label="NFS-e Nacional" size="small" variant="outlined" /></footer></main>
    </div></div>
  </WorkspaceContext.Provider>;
}
function ClientEntry() {
  const {
    issuerId
  } = useParams();
  const {
    user
  } = useAuth();
  if (issuerId.toLowerCase() !== user.issuerId?.toLowerCase()) return <Alert severity="warning">Este link pertence a outra empresa. Entre com uma conta vinculada à empresa correta. Você pode sair pelo menu da conta.</Alert>;
  return <ClientIssue />;
}
