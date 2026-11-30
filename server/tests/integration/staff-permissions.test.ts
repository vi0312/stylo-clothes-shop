import request from 'supertest'
import { beforeEach, describe, expect, it } from 'vitest'
import { createApp } from '../../src/app.js'
import { signAccessToken } from '../../src/lib/jwt.js'
import { resetDb } from '../helpers/resetDb.js'
import { createProduct } from '../factories/catalog.js'
import { createUser } from '../factories/user.js'

const app = createApp()

let adminToken: string
let staffToken: string
let staffId: number

beforeEach(async () => {
  await resetDb()
  const admin = await createUser({ email: 'admin@stylo.test', role: 'ADMIN' })
  const staff = await createUser({ email: 'staff@stylo.test', role: 'STAFF' })
  adminToken = signAccessToken(admin.id, admin.role)
  staffToken = signAccessToken(staff.id, staff.role)
  staffId = staff.id
})

function auth(token: string) {
  return { Authorization: `Bearer ${token}` }
}

type Method = 'get' | 'post' | 'patch' | 'delete'

function call(method: Method, path: string) {
  if (method === 'get') return request(app).get(path)
  if (method === 'post') return request(app).post(path)
  if (method === 'patch') return request(app).patch(path)
  return request(app).delete(path)
}

describe('staff permission matrix', () => {
  it('reaches the operational admin surfaces', async () => {
    const paths = [
      '/api/v1/admin/products',
      '/api/v1/admin/orders',
      '/api/v1/admin/inventory-receipts',
      '/api/v1/admin/categories',
      '/api/v1/admin/brands',
      '/api/v1/admin/reports/low-stock',
      '/api/v1/admin/reports/orders-by-status',
    ]

    for (const path of paths) {
      const response = await call('get', path).set(auth(staffToken))
      expect(response.status).toBe(200)
    }
  })

  it('is refused the owner-only surfaces', async () => {
    const product = await createProduct()

    const cases: [Method, string][] = [
      ['get', '/api/v1/admin/users'],
      ['get', '/api/v1/admin/reports/revenue'],
      ['get', '/api/v1/admin/reports/top-products'],
      ['get', '/api/v1/admin/reports/inventory-cost'],
      ['post', '/api/v1/admin/categories'],
      ['post', '/api/v1/admin/users'],
      ['patch', `/api/v1/admin/users/${staffId}/role`],
      ['delete', `/api/v1/admin/products/${product.id}`],
    ]

    for (const [method, path] of cases) {
      const response = await call(method, path).set(auth(staffToken)).send({})
      expect(response.status).toBe(403)
      expect(response.body.error.code).toBe('FORBIDDEN')
    }
  })

  it('edits a product but cannot delete it', async () => {
    const product = await createProduct()

    const patched = await request(app)
      .patch(`/api/v1/admin/products/${product.id}`)
      .set(auth(staffToken))
      .send({ name: 'Áo thun nhân viên sửa' })
    expect(patched.status).toBe(200)

    const removed = await request(app)
      .delete(`/api/v1/admin/products/${product.id}`)
      .set(auth(staffToken))
    expect(removed.status).toBe(403)
  })
})

describe('staff account provisioning', () => {
  it('creates a staff account that can sign in with its own permissions', async () => {
    const created = await request(app)
      .post('/api/v1/admin/users')
      .set(auth(adminToken))
      .send({
        email: 'nhanvien@stylo.test',
        password: 'matkhau123',
        fullName: 'Nhân Viên Mới',
        role: 'STAFF',
      })

    expect(created.status).toBe(201)
    expect(created.body).toMatchObject({
      email: 'nhanvien@stylo.test',
      role: 'STAFF',
      status: 'ACTIVE',
    })
    expect(created.body.permissions).toContain('ORDER_WRITE')
    expect(created.body.permissions).not.toContain('REPORT_READ')
    expect(created.text).not.toContain('passwordHash')

    const login = await request(app)
      .post('/api/v1/auth/login')
      .send({ email: 'nhanvien@stylo.test', password: 'matkhau123' })
    expect(login.status).toBe(200)
    expect(login.body.user.role).toBe('STAFF')

    const ownerSurface = await request(app)
      .get('/api/v1/admin/users')
      .set(auth(login.body.accessToken))
    expect(ownerSurface.status).toBe(403)
  })

  it('rejects a duplicate email and a customer role', async () => {
    await createUser({ email: 'taken@stylo.test' })

    const duplicate = await request(app)
      .post('/api/v1/admin/users')
      .set(auth(adminToken))
      .send({
        email: 'TAKEN@stylo.test',
        password: 'matkhau123',
        fullName: 'Trùng Email',
        role: 'STAFF',
      })
    expect(duplicate.status).toBe(409)
    expect(duplicate.body.error.code).toBe('EMAIL_TAKEN')

    const customerRole = await request(app)
      .post('/api/v1/admin/users')
      .set(auth(adminToken))
      .send({
        email: 'khach@stylo.test',
        password: 'matkhau123',
        fullName: 'Khách',
        role: 'CUSTOMER',
      })
    expect(customerRole.status).toBe(400)
  })

  it('applies a role change on the next request without a new token', async () => {
    const demoted = await request(app)
      .patch(`/api/v1/admin/users/${staffId}/role`)
      .set(auth(adminToken))
      .send({ role: 'CUSTOMER' })
    expect(demoted.status).toBe(200)
    expect(demoted.body.permissions).toEqual([])

    const refused = await request(app)
      .get('/api/v1/admin/products')
      .set(auth(staffToken))
    expect(refused.status).toBe(403)

    const restored = await request(app)
      .patch(`/api/v1/admin/users/${staffId}/role`)
      .set(auth(adminToken))
      .send({ role: 'STAFF' })
    expect(restored.status).toBe(200)
    expect(restored.body.permissions).toContain('PRODUCT_READ')

    const allowed = await request(app)
      .get('/api/v1/admin/products')
      .set(auth(staffToken))
    expect(allowed.status).toBe(200)
  })

  it('refuses a self role change', async () => {
    const otherAdmin = await createUser({ email: 'admin2@stylo.test', role: 'ADMIN' })

    const response = await request(app)
      .patch(`/api/v1/admin/users/${otherAdmin.id}/role`)
      .set(auth(signAccessToken(otherAdmin.id, otherAdmin.role)))
      .send({ role: 'STAFF' })

    expect(response.status).toBe(409)
    expect(response.body.error.code).toBe('CANNOT_CHANGE_OWN_ROLE')
  })
})
