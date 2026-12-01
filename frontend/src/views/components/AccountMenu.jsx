import { useState } from 'react';
import { Avatar, Box, Button, ButtonBase, Dialog, DialogActions, DialogContent, DialogTitle, Divider, ListItemIcon, Menu, MenuItem, Typography } from '@mui/material';
import PersonOutlineRounded from '@mui/icons-material/PersonOutlineRounded';
import LogoutRounded from '@mui/icons-material/LogoutRounded';
import ExpandMoreRounded from '@mui/icons-material/ExpandMoreRounded';
export default function AccountMenu({
  user,
  onLogout,
  loggingOut
}) {
  const [anchor, setAnchor] = useState(null);
  const [profileOpen, setProfileOpen] = useState(false);
  const name = user.name || user.email || user.username;
  const email = user.email || user.username;
  const role = user.role === 'GESTOR' ? 'Gestor do escritório' : 'Cliente / Empresa';
  const initials = name.split(/\s+/).filter(Boolean).slice(0, 2).map(part => part[0]).join('').toUpperCase();
  return <>
    <ButtonBase aria-label="Abrir menu da conta" aria-haspopup="menu" aria-expanded={Boolean(anchor)} aria-controls={anchor ? 'account-menu' : undefined} onClick={event => setAnchor(event.currentTarget)} disabled={loggingOut} sx={{
      gap: 1.25,
      borderRadius: 2,
      p: .75,
      textAlign: 'left',
      minWidth: 0,
      '&:focus-visible': {
        outline: '2px solid',
        outlineColor: 'primary.main'
      }
    }}>
      <Avatar sx={{
        width: 36,
        height: 36,
        fontSize: '.8rem',
        bgcolor: '#f1e9d7',
        color: '#896b2f',
        fontWeight: 700
      }}>{initials}</Avatar>
      <div className="user-info"><strong style={{
          maxWidth: 170,
          overflow: 'hidden',
          textOverflow: 'ellipsis',
          whiteSpace: 'nowrap'
        }}>{name}</strong><span>{role}</span></div>
      <ExpandMoreRounded sx={{
        fontSize: 18,
        color: 'text.secondary'
      }} />
    </ButtonBase>
    <Menu id="account-menu" anchorEl={anchor} open={Boolean(anchor)} onClose={() => setAnchor(null)} anchorOrigin={{
      vertical: 'bottom',
      horizontal: 'right'
    }} transformOrigin={{
      vertical: 'top',
      horizontal: 'right'
    }} slotProps={{
      paper: {
        sx: {
          mt: 1,
          minWidth: 250,
          maxWidth: 'calc(100vw - 24px)'
        }
      }
    }}>
      <Box sx={{
        px: 2,
        py: 1,
        maxWidth: 340
      }}><Typography variant="subtitle2">{name}</Typography><Typography variant="caption" color="text.secondary" sx={{
          overflowWrap: 'anywhere'
        }}>{email}</Typography></Box>
      <Divider />
      <MenuItem onClick={() => {
        setAnchor(null);
        setProfileOpen(true);
      }}><ListItemIcon><PersonOutlineRounded fontSize="small" /></ListItemIcon>Meu perfil</MenuItem>
      <MenuItem disabled={loggingOut} onClick={() => {
        setAnchor(null);
        onLogout();
      }}><ListItemIcon><LogoutRounded fontSize="small" /></ListItemIcon>{loggingOut ? 'Saindo…' : 'Sair'}</MenuItem>
    </Menu>
    <Dialog open={profileOpen} onClose={() => setProfileOpen(false)} fullWidth maxWidth="sm">
      <DialogTitle>Meu perfil</DialogTitle>
      <DialogContent><Typography variant="body2" color="text.secondary" sx={{
          mb: 3
        }}>Dados da conta cadastrada no escritório.</Typography><Box sx={{
          display: 'grid',
          gap: 2
        }}><Box><Typography variant="caption" color="text.secondary">Nome</Typography><Typography>{name}</Typography></Box><Box><Typography variant="caption" color="text.secondary">E-mail</Typography><Typography sx={{
              overflowWrap: 'anywhere'
            }}>{email}</Typography></Box><Box><Typography variant="caption" color="text.secondary">Perfil de acesso</Typography><Typography>{role}</Typography></Box></Box></DialogContent>
      <DialogActions sx={{
        px: 3,
        pb: 3
      }}><Button onClick={() => setProfileOpen(false)}>Fechar perfil</Button></DialogActions>
    </Dialog>
  </>;
}
