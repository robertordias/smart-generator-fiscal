import { downloadBlob } from "../utils/download.js";
import { useState } from 'react';
import { useAuth, useResource } from "../contexts/index.js";
import { date, money } from "../utils/formatters.js";
export function useShareNoteController({
  note,
  company,
  onClose
}) {
  const {
    services: backend
  } = useAuth();
  const sharing = useResource(backend.nfse.sharingQuery(note.id));
  const [phone, setPhone] = useState('');
  const [email, setEmail] = useState(null);
  const [error, setError] = useState(null);
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState(false);
  const destination = email ?? sharing.data?.email ?? '';
  const isCancelled = note.status === 'CANCELLED';
  const message = `NFS-e ${note.officialNumber || ''} · ${company?.name || 'SA Trindade'}\n${note.environment === 'HOMOLOGACAO' ? 'HOMOLOGAÇÃO — sem validade fiscal\n' : ''}${isCancelled ? 'NOTA CANCELADA\n' : ''}Competência: ${date(note.competence)}\nValor: ${money(note.amount)}\nConsulta e DANFSe: ${sharing.data?.consultationUrl || ''}`;
  const digits = phone.replace(/\D/g, '');
  const number = digits.length === 10 || digits.length === 11 ? `55${digits}` : digits;
  async function xml(share = false) {
    setBusy(true);
    setError(null);
    setNotice('');
    try {
      const blob = await backend.nfse.file(note.id, "xml");
      const filename = `nfse-${note.officialNumber || note.id}.xml`;
      const file = new File([blob], filename, {
        type: 'application/xml'
      });
      if (share && navigator.canShare?.({
        files: [file]
      })) {
        await navigator.share({
          title: 'NFS-e · SA Trindade',
          text: message,
          files: [file]
        });
        return;
      }
      downloadBlob(blob, filename);
      if (share) setNotice('O navegador não oferece compartilhamento de arquivos. XML baixado para anexar manualmente.');
    } catch (e) {
      if (e.name !== 'AbortError') setError(e);
    } finally {
      setBusy(false);
    }
  }
  async function copy() {
    try {
      await navigator.clipboard.writeText(message);
      setNotice('Mensagem com o link da consulta copiada.');
    } catch {
      setError(new Error('Não foi possível copiar. Selecione o texto da mensagem e copie manualmente.'));
    }
  }
  return {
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
  };
}
