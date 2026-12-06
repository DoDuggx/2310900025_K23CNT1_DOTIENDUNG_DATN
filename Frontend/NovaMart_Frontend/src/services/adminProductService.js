import { apiRequest } from './apiClient'

const route = '/admin/products'

export async function getAdminProducts(signal) {
  const products = await apiRequest(route, { authenticated: true, signal })
  return products.map(toAdminProduct)
}

export async function saveAdminProduct(product, id) {
  const body = {
    name: product.name, categoryId: product.category, sku: product.sku, slug: product.slug,
    brand: product.brand, price: product.price, stockQty: product.stockQty, active: product.active,
    image: product.image, gallery: product.gallery, description: product.description, specs: product.specs,
    oldPrice: product.oldPrice, badge: product.badge,
  }
  const result = await apiRequest(id == null ? route : route + '/' + encodeURIComponent(id), {
    method: id == null ? 'POST' : 'PUT',
    body: JSON.stringify(body),
    authenticated: true,
  })
  return toAdminProduct(result)
}

export function deactivateAdminProduct(id) {
  return apiRequest(route + '/' + encodeURIComponent(id), { method: 'DELETE', authenticated: true })
}

function toAdminProduct(product) {
  return { ...product, category: String(product.categoryId) }
}
