import { useRecipientLinksController } from "../../controllers/RecipientLinksController.js";
import { Alert, Button, Checkbox, Dialog, DialogActions, DialogContent, DialogTitle, FormControlLabel, MenuItem, TextField, Typography } from '@mui/material';
import { cnpj } from "../../utils/formatters.js";
import { ErrorBox, Loading } from "./Common.jsx";
export default function RecipientLinks({
  initialId = '',
  onClose,
  onSaved
}) {
  const {
    companies,
    catalog,
    recipientId,
    setRecipientId,
    selected,
    setSelected,
    busy,
    error,
    recipient,
    save
  } = useRecipientLinksController({
    onClose,
    onSaved,
    initialId
  });
  return <Dialog open fullWidth maxWidth="sm" onClose={() => !busy && onClose()}><form onSubmit={save}>
    <DialogTitle>Vincular tomador a prestadores</DialogTitle><DialogContent>
      <Alert severity="info" sx={{
          mb: 2
        }}>O mesmo tomador ficará disponível para os prestadores selecionados. Edições do cadastro serão compartilhadas; notas e rascunhos existentes mantêm os dados originais.</Alert>
      <ErrorBox error={error || catalog.error || companies.error} onRetry={catalog.reload} />
      {catalog.loading ? <Loading /> : <TextField select required label="Tomador existente" value={recipientId} disabled={busy} onChange={e => {
          setRecipientId(e.target.value);
          setSelected([]);
        }} helperText="Cadastros anteriores com o mesmo CPF/CNPJ permanecem separados para revisão.">{catalog.data?.map(row => <MenuItem key={row.id} value={row.id}>{row.values.name} · {cnpj(row.values.taxId)} · {companies.data?.find(c => c.id === row.issuerIds[0])?.name}</MenuItem>)}</TextField>}
      {!catalog.loading && !catalog.data?.length && <Typography sx={{
          mt: 2
        }}>Cadastre primeiro um tomador em uma empresa emitente.</Typography>}
      {recipient && <><Typography variant="subtitle2" sx={{
            mt: 3,
            mb: 1
          }}>Prestadores / empresas emitentes</Typography>{companies.data?.map(company => {
            const linked = recipient.issuerIds.includes(company.id);
            return <FormControlLabel key={company.id} sx={{
              display: 'flex'
            }} label={`${company.name}${linked ? ' — já vinculado' : ''}`} control={<Checkbox disabled={busy || linked} checked={linked || selected.includes(company.id)} onChange={e => setSelected(current => e.target.checked ? [...current, company.id] : current.filter(id => id !== company.id))} />} />;
          })}</>}
    </DialogContent><DialogActions sx={{
        p: 3
      }}><Button color="secondary" disabled={busy} onClick={onClose}>Cancelar</Button><Button type="submit" variant="contained" disabled={busy || !recipient || !selected.length}>{busy ? 'Vinculando…' : 'Salvar vínculos'}</Button></DialogActions>
  </form></Dialog>;
}
