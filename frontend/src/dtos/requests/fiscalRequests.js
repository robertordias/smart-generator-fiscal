const fiscalFields = ['effectiveFrom', 'lc116', 'nationalService', 'cnae', 'description', 'issRate', 'irrfRate', 'pisRate', 'cofinsRate', 'csllRate', 'inssRate', 'issWithheld', 'variantName', 'nbs'];
export const toFiscalDefaultsRequest = input => Object.fromEntries(fiscalFields.filter(key => Object.hasOwn(input, key)).map(key => [key, input[key]]));
