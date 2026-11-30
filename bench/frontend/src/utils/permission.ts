import { useAuthStore } from '@/store/auth';

export function hasPerm(perm?: string): boolean {
  if (!perm) return true;
  const perms = useAuthStore.getState().permissions;
  if (perms.includes(perm)) return true;
  const legacyReadPermissions: Record<string, string> = {
    'product:read': 'product:list',
    'product:category:read': 'product:category:list',
    'order:read': 'order:list',
    'inventory:warn:read': 'inventory:warn:list',
    'inventory:record:read': 'inventory:record:list',
    'sys:user:read': 'sys:user:list',
    'sys:role:read': 'sys:role:list',
    'sys:menu:read': 'sys:menu:list'
  };
  return legacyReadPermissions[perm] ? perms.includes(legacyReadPermissions[perm]) : false;
}
