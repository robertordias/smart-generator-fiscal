import { useState } from "react";
import { useAuth, useResource, useServices } from "../contexts/index.js";
export function useWorkspaceController() {
  const backend = useServices();
  const {
    user,
    logout,
    loggingOut,
    can,
    selectCompany
  } = useAuth();
  const [logoutError, setLogoutError] = useState(null);
  async function handleLogout() {
    setLogoutError(null);
    try {
      await logout();
    } catch (error) {
      setLogoutError(error.message);
    }
  }
  const companies = useResource(backend.companies.listQuery());
  const [issuerId, setIssuerId] = useState(user.issuerId || '');
  const [companyError, setCompanyError] = useState(null);
  async function changeCompany(value) {
    try {
      setCompanyError(null);
      await selectCompany(value);
      setIssuerId(value);
      return true;
    } catch (error) {
      setCompanyError(error.message);
      return false;
    }
  }
  const selectedIssuer = companies.data?.find(company => company.id === issuerId);
  return {
    user,
    loggingOut,
    can,
    logoutError,
    handleLogout,
    companies,
    issuerId,
    companyError,
    changeCompany,
    selectedIssuer
  };
}
