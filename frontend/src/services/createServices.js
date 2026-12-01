import { AuthService } from './AuthService.js';
import { CompanyService } from './CompanyService.js';
import { RecipientService } from './RecipientService.js';
import { FiscalSettingsService } from './FiscalSettingsService.js';
import { DraftService } from './DraftService.js';
import { NfseService } from './NfseService.js';
import { CredentialService } from './CredentialService.js';
import { OfficeService } from './OfficeService.js';
import { ClientAccessService } from './ClientAccessService.js';
import { ClientEmissionService } from './ClientEmissionService.js';
import { MunicipalityService } from './MunicipalityService.js';
export function createServices(http) {
  return Object.freeze({
    auth: new AuthService(http),
    companies: new CompanyService(http),
    recipients: new RecipientService(http),
    fiscalSettings: new FiscalSettingsService(http),
    drafts: new DraftService(http),
    nfse: new NfseService(http),
    credentials: new CredentialService(http),
    office: new OfficeService(http),
    clientAccess: new ClientAccessService(http),
    clientEmission: new ClientEmissionService(http),
    municipalities: new MunicipalityService(http)
  });
}
