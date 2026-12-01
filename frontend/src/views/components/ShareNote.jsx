import { useShareNoteController } from "../../controllers/ShareNoteController.js";
import { Alert, Button, Dialog, DialogActions, DialogContent, DialogTitle, Stack, TextField, Typography } from '@mui/material';
import WhatsApp from '@mui/icons-material/WhatsApp';
import EmailOutlined from '@mui/icons-material/EmailOutlined';
import { ErrorBox, Loading } from "./Common.jsx";
export default function ShareNote({
  note,
  company,
  onClose
}) {
  const {
    sharing,
    phone,
    setPhone,
    setEmail,
    error,
    notice,
    busy,
    destination,
    isCancelled,
    message,
    number,
    xml,
    copy
  } = useShareNoteController({
    note,
    company,
    onClose
  });
  return <Dialog open fullWidth maxWidth="sm" onClose={() => !busy && onClose()}><DialogTitle>Compartilhar nota fiscal</DialogTitle><DialogContent>
    <ErrorBox error={error || sharing.error} />{sharing.loading ? <Loading /> : sharing.data && <>
      <Alert severity={isCancelled ? 'warning' : 'info'} sx={{
          mb: 2
        }}>{isCancelled ? 'Esta nota está cancelada. Essa informação acompanhará a mensagem.' : 'WhatsApp e e-mail serão abertos com a mensagem pronta. Você confirma o envio no aplicativo escolhido.'}</Alert>
      <Typography variant="body2" sx={{
          mb: 2
        }}>Tomador: {sharing.data.recipientName || 'Informado na nota'}</Typography>
      <Stack gap={2}><TextField label="WhatsApp do destinatário" value={phone} onChange={e => setPhone(e.target.value.replace(/[^0-9+() -]/g, '').slice(0, 22))} helperText="Informe DDD e número. O código 55 é incluído para números brasileiros." />
        <Button component="a" startIcon={<WhatsApp />} href={`https://wa.me/${number}?text=${encodeURIComponent(message)}`} target="_blank" rel="noopener noreferrer" variant="outlined" disabled={number.length < 12 || number.length > 15}>Abrir WhatsApp com link</Button>
        <TextField label="E-mail do destinatário" type="email" value={destination} onChange={e => setEmail(e.target.value)} />
        <Button component="a" startIcon={<EmailOutlined />} href={`mailto:${encodeURIComponent(destination)}?subject=${encodeURIComponent(`NFS-e ${note.officialNumber || ''} · ${company?.name || 'SA Trindade'}`)}&body=${encodeURIComponent(message)}`} variant="outlined" disabled={!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(destination)}>Abrir e-mail com link</Button>
        <TextField label="Mensagem para compartilhar" multiline minRows={5} value={message} slotProps={{
            input: {
              readOnly: true
            }
          }} />
      </Stack>
      <Typography variant="caption" color="text.secondary" display="block" sx={{
          mt: 2
        }}>O link abre a consulta oficial, onde é possível obter o DANFSe. Para anexos, baixe o XML e o PDF da consulta ou use o compartilhamento de XML quando suportado pelo aparelho.</Typography>
      {notice && <Alert severity="info" sx={{
          mt: 2
        }}>{notice}</Alert>}
    </>}
  </DialogContent><DialogActions sx={{
      p: 3,
      flexWrap: 'wrap'
    }}><Button disabled={busy} onClick={onClose}>Fechar</Button><Button disabled={busy || !sharing.data} onClick={copy}>Copiar mensagem</Button><Button disabled={busy || !sharing.data} onClick={() => xml(false)}>Baixar XML</Button><Button variant="contained" disabled={busy || !sharing.data} onClick={() => xml(true)}>Compartilhar XML</Button></DialogActions></Dialog>;
}
