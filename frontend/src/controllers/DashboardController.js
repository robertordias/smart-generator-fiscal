import { useServices, useAuth, useResource, useWorkspace } from "../contexts/index.js";
import { useState } from 'react';
import { money, today } from "../utils/formatters.js";
export function useDashboardController() {
  const backend = useServices();
  const {
    user
  } = useAuth();
  const {
    issuerId,
    companies,
    isManager
  } = useWorkspace();
  const [environment, setEnvironment] = useState('PRODUCAO');
  const [referenceDate, setReferenceDate] = useState(today());
  const operation = useResource(backend.office.dashboardQuery({
    issuerId,
    referenceDate,
    environment
  }));
  const summary = useResource(backend.office.summaryQuery({
    issuerId,
    referenceDate: today()
  }));
  const recent = useResource(backend.drafts.listQuery({
    issuerId,
    size: 5
  }));
  const [selected, setSelected] = useState(null);
  const name = id => companies.data?.find(c => c.id === id)?.name || 'Empresa';
  const metrics = [{
    label: 'Faturamento do dia',
    value: operation.data ? money(operation.data.dayRevenue) : '—',
    note: `${operation.data?.dayNotes || 0} notas autorizadas · canceladas excluídas`,
    icon: "AccountBalanceWalletOutlined"
  }, {
    label: 'Faturamento do mês',
    value: operation.data ? money(operation.data.monthRevenue) : '—',
    note: 'Valores brutos das NFS-e autorizadas no mês',
    icon: "CalendarMonthOutlined"
  }, {
    label: 'Notas autorizadas no mês',
    value: operation.data?.monthNotes ?? '—',
    note: environment === 'PRODUCAO' ? 'Produção · exclui canceladas' : 'Homologação · sem validade fiscal',
    icon: "DescriptionOutlined"
  }, {
    label: 'Emissões pendentes',
    value: operation.data?.pending ?? '—',
    note: 'Prontas, em transmissão ou aguardando confirmação',
    icon: "BusinessOutlined"
  }];
  return {
    user,
    companies,
    isManager,
    environment,
    setEnvironment,
    referenceDate,
    setReferenceDate,
    operation,
    summary,
    recent,
    selected,
    setSelected,
    name,
    metrics
  };
}
