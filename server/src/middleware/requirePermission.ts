import type { RequestHandler } from 'express'
import type { Permission } from '../lib/permissions.js'
import { forbidden, unauthorized } from '../utils/errors.js'

/** Every listed permission is required; a route that accepts one of several must say so itself. */
export function requirePermission(...required: Permission[]): RequestHandler {
  return (request, _response, next) => {
    if (!request.user) {
      next(unauthorized('UNAUTHORIZED', 'Missing access token'))
      return
    }

    if (required.some((permission) => !request.user?.permissions.includes(permission))) {
      next(forbidden('FORBIDDEN', 'You do not have permission to access this resource'))
      return
    }

    next()
  }
}
