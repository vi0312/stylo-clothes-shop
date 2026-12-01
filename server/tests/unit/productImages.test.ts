import { describe, expect, it } from 'vitest'
import { productCoverUrl, productImageUrlFor } from '../../src/lib/productImages.js'

const black = { url: '/uploads/products/den.jpg', color: 'Đen', position: 0 }
const shared = { url: '/uploads/products/chung.jpg', color: null, position: 1 }
const sharedLater = { url: '/uploads/products/chung-2.jpg', color: null, position: 3 }
const white = { url: '/uploads/products/trang.jpg', color: 'Trắng', position: 2 }

describe('productImageUrlFor', () => {
  it('returns the colour image before the shared one', () => {
    expect(productImageUrlFor([shared, black], 'Đen')).toBe(black.url)
  })

  it('falls back to the shared image when the colour has none', () => {
    expect(productImageUrlFor([black, shared, white], 'Trắng')).toBe(white.url)
    expect(productImageUrlFor([black, shared], 'Xám')).toBe(shared.url)
  })

  it('falls back to the first image when nothing is shared', () => {
    expect(productImageUrlFor([white, black], 'Xám')).toBe(black.url)
  })

  it('never mixes in another colour image', () => {
    expect(productImageUrlFor([black, white], 'Trắng')).toBe(white.url)
  })

  it('returns null when the product has no images', () => {
    expect(productImageUrlFor([], 'Đen')).toBeNull()
  })
})

describe('productCoverUrl', () => {
  it('prefers the shared image even when a colour image sits first', () => {
    expect(productCoverUrl([black, shared])).toBe(shared.url)
    expect(productCoverUrl([black, sharedLater, shared])).toBe(shared.url)
  })

  it('falls back to the first image when every image belongs to a colour', () => {
    expect(productCoverUrl([white, black])).toBe(black.url)
  })

  it('returns null when the product has no images', () => {
    expect(productCoverUrl([])).toBeNull()
  })
})
