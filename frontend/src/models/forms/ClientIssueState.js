import { today } from "../../utils/formatters.js";
export const empty = () => ({
  competence: today(),
  recipientId: '',
  model: '',
  amount: '',
  complement: '',
  draftId: '',
  noteId: '',
  key: '',
  signature: ''
});
