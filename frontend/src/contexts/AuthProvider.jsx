import { AuthContext } from './AuthContext.js';
import { useAuthController } from '../controllers/useAuthController.js';
export function AuthProvider({
  children
}) {
  const controller = useAuthController();
  return <AuthContext.Provider value={controller}>{children}</AuthContext.Provider>;
}
