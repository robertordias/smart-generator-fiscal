import { useServices, useResource } from "../contexts/index.js";
import { useEffect, useRef, useState } from 'react';
export function useMunicipalityPickerController({
  value,
  onChange,
  required = false,
  disabled = false,
  label = 'Município da prestação',
  helperText
}) {
  const backend = useServices();
  const catalog = useResource(backend.municipalities.listQuery());
  const [input, setInput] = useState('');
  const inputRef = useRef(null);
  const selected = catalog.data?.find(city => city.id === value) || null;
  const invalid = !disabled && (!!input.trim() && !selected || required && !selected);
  useEffect(() => {
    inputRef.current?.setCustomValidity(invalid ? 'Selecione um município na lista.' : '');
  }, [invalid]);
  return {
    catalog,
    input,
    setInput,
    inputRef,
    selected,
    invalid
  };
}
