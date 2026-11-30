import { Prisma, type Role, type UserStatus } from '../../generated/prisma/client.js'
import { hashPassword } from '../../lib/password.js'
import { conflict, notFound } from '../../utils/errors.js'
import { toPublicUser, type PublicUser } from './user.dto.js'
import * as repository from './users.repository.js'
import type { AdminUserListQuery, CreateAdminUserInput } from './users.schema.js'

export interface AdminUserPage {
  items: PublicUser[]
  page: number
  limit: number
  total: number
}

export async function listUsers(query: AdminUserListQuery): Promise<AdminUserPage> {
  const { users, total } = await repository.listUsers(query)

  return {
    items: users.map(toPublicUser),
    page: query.page,
    limit: query.limit,
    total,
  }
}

export async function createUser(input: CreateAdminUserInput): Promise<PublicUser> {
  try {
    const user = await repository.createUser({
      email: input.email.toLowerCase(),
      passwordHash: await hashPassword(input.password),
      fullName: input.fullName,
      phone: input.phone ?? null,
      role: input.role,
    })
    return toPublicUser(user)
  } catch (error) {
    if (error instanceof Prisma.PrismaClientKnownRequestError && error.code === 'P2002') {
      throw conflict('EMAIL_TAKEN', 'Email is already registered')
    }
    throw error
  }
}

export async function setUserStatus(
  actor: PublicUser,
  id: number,
  status: UserStatus,
): Promise<PublicUser> {
  if (actor.id === id && status === 'DISABLED') {
    throw conflict('CANNOT_DISABLE_SELF', 'You cannot disable your own account')
  }

  const user = await repository.setUserStatus(id, status)
  if (!user) throw notFound('NOT_FOUND', `User ${id} not found`)

  return toPublicUser(user)
}

export async function setUserRole(
  actor: PublicUser,
  id: number,
  role: Role,
): Promise<PublicUser> {
  // Role comes from the user row on every request, so a self-demotion would silently lock the
  // caller out of the screens they are standing on.
  if (actor.id === id) {
    throw conflict('CANNOT_CHANGE_OWN_ROLE', 'You cannot change your own role')
  }

  const user = await repository.setUserRole(id, role)
  if (!user) throw notFound('NOT_FOUND', `User ${id} not found`)

  return toPublicUser(user)
}
