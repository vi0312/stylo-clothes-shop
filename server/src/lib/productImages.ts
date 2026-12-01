/**
 * Images with a `color` belong to exactly one colour; images with `color = null`
 * are shared by every colour and act as the product cover.
 */
export interface ProductImageRef {
  url: string
  color: string | null
  position: number
}

/**
 * Picks the image for a selected colour: the colour's own image first, then the
 * shared image, then whatever image exists so the gallery is never empty.
 */
export function productImageUrlFor(
  images: readonly ProductImageRef[],
  color: string | null = null,
): string | null {
  let colorImage: ProductImageRef | null = null
  let sharedImage: ProductImageRef | null = null
  let firstImage: ProductImageRef | null = null

  for (const image of images) {
    if (firstImage === null || image.position < firstImage.position) {
      firstImage = image
    }
    if (image.color === null) {
      if (sharedImage === null || image.position < sharedImage.position) {
        sharedImage = image
      }
    } else if (color !== null && image.color === color) {
      if (colorImage === null || image.position < colorImage.position) {
        colorImage = image
      }
    }
  }

  return (colorImage ?? sharedImage ?? firstImage)?.url ?? null
}

/** The cover is the shared image; products with only colour images fall back to the first one. */
export function productCoverUrl(images: readonly ProductImageRef[]): string | null {
  return productImageUrlFor(images, null)
}
