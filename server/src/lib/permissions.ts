import type { Role } from '../generated/prisma/client.js'

/**
 * Capability codes are the contract between the API and the admin app: routes guard with
 * requirePermission, and the user payload carries the caller's list so the client renders the
 * same matrix instead of keeping a second copy of it.
 */
export const PERMISSIONS = [
  'PRODUCT_READ',
  'PRODUCT_WRITE',
  'PRODUCT_DELETE',
  'TAXONOMY_READ',
  'TAXONOMY_WRITE',
  'ORDER_READ',
  'ORDER_WRITE',
  'INVENTORY_READ',
  'INVENTORY_WRITE',
  'REPORT_READ',
  'REPORT_OPERATIONS_READ',
  'USER_READ',
  'USER_WRITE',
] as const

export type Permission = (typeof PERMISSIONS)[number]

/**
 * Staff run the shop floor: orders, stock, the catalog and its read-only taxonomy.
 * Money (revenue, COGS), taxonomy structure, product deletion and accounts stay with the owner.
 */
const STAFF_PERMISSIONS = [
  'PRODUCT_READ',
  'PRODUCT_WRITE',
  'TAXONOMY_READ',
  'ORDER_READ',
  'ORDER_WRITE',
  'INVENTORY_READ',
  'INVENTORY_WRITE',
  'REPORT_OPERATIONS_READ',
] as const satisfies readonly Permission[]

const ROLE_PERMISSIONS: Record<Role, readonly Permission[]> = {
  CUSTOMER: [],
  STAFF: STAFF_PERMISSIONS,
  ADMIN: PERMISSIONS,
}

export function permissionsFor(role: Role): Permission[] {
  return [...ROLE_PERMISSIONS[role]]
}
