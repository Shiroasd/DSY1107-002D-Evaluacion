import { UserProfile } from '../models/user-profile.model';

export function inventoryPermissions(user: Pick<UserProfile, 'isAdmin' | 'scopes'> | null) {
  const admin = user?.isAdmin === true;
  const has = (scope: string) => user?.scopes.includes(scope) === true;
  return {
    create: admin || has('OT.Create'),
    update: admin || has('OT.Create') || has('OT.Update'),
    delete: admin || has('OT.Delete')
  };
}
