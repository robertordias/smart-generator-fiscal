import { useCompanyRegistrationController } from "../../controllers/CompanyRegistrationController.js";
import { Dialog, DialogContent, DialogTitle, Typography } from '@mui/material';
import { cnpj } from "../../utils/formatters.js";
import { ErrorBox, FieldValue, Loading } from "./Common.jsx";
export default function CompanyRegistration({
  company,
  onClose
}) {
  const {
    registration,
    r
  } = useCompanyRegistrationController({
    company,
    onClose
  });
  return <Dialog open fullWidth maxWidth="md" onClose={onClose}><DialogTitle>Dados da empresa</DialogTitle><DialogContent>
    <Typography variant="h6">{company.name}</Typography><Typography color="text.secondary" sx={{
        mb: 3
      }}>{cnpj(company.cnpj)} · IBGE {company.municipality}</Typography>
    <ErrorBox error={registration.error} onRetry={registration.reload} />{registration.loading ? <Loading /> : r && <div className="field-grid">
      {Object.entries({
          'Nome fantasia': r.tradeName,
          'Inscrição estadual': r.stateRegistration,
          'Inscrição municipal': r.municipalRegistration,
          CNAE: r.cnae,
          'Tributação informada no CSV': r.taxationReference,
          Logradouro: r.street,
          Número: r.number,
          Complemento: r.complement,
          CEP: r.zip,
          Bairro: r.neighborhood,
          Cidade: r.city,
          UF: r.uf,
          Telefone: r.phone,
          'E-mail': r.email
        }).map(([label, value]) => <FieldValue key={label} label={label}>{value || '—'}</FieldValue>)}
    </div>}
  </DialogContent></Dialog>;
}
