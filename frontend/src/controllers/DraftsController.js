import { useServices, useResource } from "../contexts/index.js";
import { useState } from 'react';
export function useDraftsController({
  issuerId,
  companies,
  isManager
}) {
  const backend = useServices();
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);
  const [selected, setSelected] = useState(null);
  const invalid = from && to && from > to;
  const drafts = useResource(invalid ? null : backend.drafts.listQuery({
    issuerId,
    from,
    to,
    page,
    size
  }));
  const name = id => companies.data?.find(c => c.id === id)?.name || 'Empresa';
  return {
    from,
    setFrom,
    to,
    setTo,
    page,
    setPage,
    size,
    setSize,
    selected,
    setSelected,
    invalid,
    drafts,
    name
  };
}
