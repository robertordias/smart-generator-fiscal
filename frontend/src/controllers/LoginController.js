import { useState } from 'react';
import { useAuth } from "../contexts/index.js";
export function useLoginController() {
  const {
    login,
    expired,
    authConfig
  } = useAuth();
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [show, setShow] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await login(username, password);
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  }
  return {
    expired,
    authConfig,
    username,
    setUsername,
    password,
    setPassword,
    show,
    setShow,
    busy,
    error,
    submit
  };
}
