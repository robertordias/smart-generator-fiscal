import { Recipient } from '../../models/Recipient.js';
import { Company } from '../../models/Company.js';
import { FiscalNote } from '../../models/FiscalNote.js';
import { Session } from '../../models/Session.js';
/** Map only the session contract; never forward token fields to the UI. */
/** @param {import("./contracts.js").SessionResponse} data */
export const toSession = data => new Session(data);
export const toCompany = data => new Company(data);
export const toCompanies = data => data.map(toCompany);
export const toFiscalNote = data => new FiscalNote(data);
export const toNotePage = data => ({
  ...data,
  items: data.items.map(toFiscalNote)
});

export const toRecipient = data => new Recipient(data);
export const toRecipients = data => data.map(toRecipient);
