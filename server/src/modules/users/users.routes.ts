import { Router } from 'express'
import { currentUser, requireAuth } from '../../middleware/auth.js'
import { requirePermission } from '../../middleware/requirePermission.js'
import { parseBody, parseParams, parseQuery } from '../../middleware/validate.js'
import {
  adminUserListQuerySchema,
  createAdminUserSchema,
  patchUserRoleSchema,
  patchUserStatusSchema,
  userIdParamsSchema,
} from './users.schema.js'
import * as userService from './users.service.js'

export const adminUsersRouter = Router()

adminUsersRouter.use('/admin/users', requireAuth)

adminUsersRouter.get('/admin/users', requirePermission('USER_READ'), async (request, response) => {
  const query = parseQuery(adminUserListQuerySchema, request)
  response.json(await userService.listUsers(query))
})

adminUsersRouter.post(
  '/admin/users',
  requirePermission('USER_WRITE'),
  async (request, response) => {
    const input = parseBody(createAdminUserSchema, request)
    response.status(201).json(await userService.createUser(input))
  },
)

adminUsersRouter.patch(
  '/admin/users/:id/status',
  requirePermission('USER_WRITE'),
  async (request, response) => {
    const { id } = parseParams(userIdParamsSchema, request)
    const input = parseBody(patchUserStatusSchema, request)
    response.json(await userService.setUserStatus(currentUser(request), id, input.status))
  },
)

adminUsersRouter.patch(
  '/admin/users/:id/role',
  requirePermission('USER_WRITE'),
  async (request, response) => {
    const { id } = parseParams(userIdParamsSchema, request)
    const input = parseBody(patchUserRoleSchema, request)
    response.json(await userService.setUserRole(currentUser(request), id, input.role))
  },
)
