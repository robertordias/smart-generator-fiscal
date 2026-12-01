import { today } from "../../utils/formatters.js";
import { defaultTaxes } from "../../domain/invoiceCalculations.js";
export const blankInvoice = () => ({
  step: 0,
  competence: today(),
  variantName: 'Padrão',
  recipientId: '',
  recipient: {
    taxId: '',
    name: '',
    email: '',
    address: null
  },
  items: [],
  quantity: '1',
  unitPrice: '',
  manual: false,
  description: '',
  reason: '',
  paymentMethod: 'NONE',
  dueDate: '',
  discount: '0',
  discountType: 'UNCONDITIONAL',
  complement: '',
  serviceMunicipality: '',
  useIssuerMunicipality: true,
  municipalServiceCode: '',
  taxes: defaultTaxes(),
  cst: '01',
  approxMode: '',
  approx: {
    simples: '',
    federal: '',
    state: '',
    municipal: ''
  },
  savedAttempt: null,
  pendingEmission: null
});
