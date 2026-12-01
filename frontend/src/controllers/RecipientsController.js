import { useServices, useResource, useWorkspace } from "../contexts/index.js";
import { useState } from 'react';
import { cnpj } from "../utils/formatters.js";
export function useRecipientsController() {
  const backend = useServices();
  const {
    issuerId,
    setIssuerId,
    companies,
    isManager,
    can
  } = useWorkspace();
  const recipients = useResource(issuerId ? backend.recipients.listQuery(issuerId) : null);
  const [search, setSearch] = useState('');
  const [editing, setEditing] = useState(null);
  const [linking, setLinking] = useState(null);
  const [linked, setLinked] = useState(false);
  const rows = recipients.data?.filter(row => `${row.values.name} ${row.values.taxId} ${cnpj(row.values.taxId)}`.toLocaleLowerCase('pt-BR').includes(search.toLocaleLowerCase('pt-BR'))) || [];
  return {
    issuerId,
    setIssuerId,
    companies,
    isManager,
    can,
    recipients,
    search,
    setSearch,
    editing,
    setEditing,
    linking,
    setLinking,
    linked,
    setLinked,
    rows
  };
}
