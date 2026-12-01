/** Local presentation of permissions; the API remains the authorization authority. */
export class User {
  constructor(data) {
    const fields = ['username', 'email', 'name', 'tenantId', 'issuerId', 'role', 'mode', 'securityRole', 'companyIds', 'allCompanies'];
    for (const field of fields) this[field] = data[field];
    this.permissions = Array.isArray(data.permissions) ? Object.freeze([...data.permissions]) : null;
    Object.freeze(this);
  }
  can(permission) {
    return this.permissions?.includes(permission) ?? this.role === 'GESTOR';
  }
}
