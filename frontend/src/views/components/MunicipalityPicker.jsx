import { useMunicipalityPickerController } from "../../controllers/MunicipalityPickerController.js";
import { Autocomplete, createFilterOptions, TextField } from '@mui/material';
const filterOptions = createFilterOptions({
  limit: 50,
  stringify: city => `${city.name} ${city.uf} ${city.id}`
});
export default function MunicipalityPicker({
  value,
  onChange,
  required = false,
  disabled = false,
  label = 'Município da prestação',
  helperText
}) {
  const {
    catalog,
    input,
    setInput,
    inputRef,
    selected,
    invalid
  } = useMunicipalityPickerController({
    value,
    onChange,
    helperText,
    required,
    disabled,
    label
  });
  return <Autocomplete disabled={disabled} options={catalog.data || []} value={selected} inputValue={input} loading={catalog.loading} filterOptions={filterOptions} getOptionLabel={city => `${city.name} / ${city.uf}`} isOptionEqualToValue={(a, b) => a.id === b.id} clearOnBlur={false} noOptionsText={catalog.error ? 'Não foi possível carregar as cidades. Atualize a página.' : 'Nenhum município encontrado'} loadingText="Carregando municípios…" onChange={(_, city) => onChange(city?.id || '')} onInputChange={(_, text, reason) => {
    setInput(text);
    if (reason === 'input' || reason === 'clear') onChange('');
  }} renderInput={params => <TextField {...params} required={required} inputRef={inputRef} label={label} placeholder="Digite a cidade ou UF" error={!!catalog.error || invalid} helperText={catalog.error ? 'Não foi possível carregar o catálogo. Atualize a página para tentar novamente.' : invalid ? 'Selecione uma cidade da lista.' : selected ? `Código IBGE: ${selected.id}` : required ? 'Selecione o município onde o serviço foi prestado.' : helperText || 'Município do prestador.'} />} />;
}
