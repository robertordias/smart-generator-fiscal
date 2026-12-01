import { today } from "../../utils/formatters.js";
export const blankPolicy = () => ({
  effectiveFrom: today(),
  lc116: '',
  nationalService: '',
  cnae: '',
  description: '',
  issRate: 0,
  irrfRate: 0,
  pisRate: 0,
  cofinsRate: 0,
  csllRate: 0,
  inssRate: 0,
  issWithheld: false,
  variantName: 'Padrão',
  nbs: ''
});
