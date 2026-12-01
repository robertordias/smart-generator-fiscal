import Workspace from "../views/layout/Workspace.jsx";
import { Brand } from "../views/components/Brand.jsx";
import { Box } from '@mui/material';
import { useAuth } from "../contexts/index.js";
import Login from "../views/pages/Login.jsx";
import { ErrorBox, Loading } from "../views/components/Common.jsx";
export default function App() {
  const {
    user,
    initializing,
    restoreError,
    restore
  } = useAuth();
  if (initializing) return <Box sx={{
    minHeight: '100vh',
    display: 'grid',
    placeItems: 'center'
  }}><Loading /></Box>;
  if (restoreError) return <Box sx={{
    maxWidth: 560,
    mx: 'auto',
    mt: 10,
    p: 3
  }}><Brand /><Box sx={{
      mt: 4
    }}><ErrorBox error={restoreError} onRetry={restore} /></Box></Box>;
  return user ? <Workspace /> : <Login />;
}
