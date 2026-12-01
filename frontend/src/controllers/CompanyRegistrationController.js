import { useServices, useResource } from "../contexts/index.js";
export function useCompanyRegistrationController({
  company,
  onClose
}) {
  const backend = useServices();
  const registration = useResource(backend.companies.registrationQuery(company.id));
  const r = registration.data;
  return {
    registration,
    r
  };
}
