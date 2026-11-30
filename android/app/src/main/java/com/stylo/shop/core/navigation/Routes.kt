package com.stylo.shop.core.navigation

import kotlinx.serialization.Serializable

@Serializable
data object AuthGraph

@Serializable
data object CustomerGraph

@Serializable
data object AdminGraph

@Serializable
data object LoginRoute

@Serializable
data object RegisterRoute

@Serializable
data object ForgotPasswordRoute

@Serializable
data object HomeRoute

@Serializable
data class CatalogRoute(val categoryId: Long? = null, val focusSearch: Boolean = false)

@Serializable
data class ProductDetailRoute(val productId: Long)

@Serializable
data object CartRoute

@Serializable
data object CheckoutRoute

@Serializable
data object OrdersRoute

@Serializable
data class OrderDetailRoute(val orderId: Long)

@Serializable
data object AdminDashboardRoute
@Serializable
data object AdminProductsRoute
@Serializable
data object AdminProductCreateRoute
@Serializable
data class AdminProductEditRoute(val productId: Long)
@Serializable
data object AdminUsersRoute

@Serializable
data object AdminUserCreateRoute

@Serializable
data object AdminReportsRoute

@Serializable
data object AdminTaxonomyRoute

@Serializable
data object AdminOrdersRoute

@Serializable
data class AdminOrderDetailRoute(val orderId: Long)

@Serializable
data object AdminInventoryRoute

@Serializable
data object AdminReceiptCreateRoute

@Serializable
data class AdminReceiptDetailRoute(val receiptId: Long)

@Serializable
data object ProfileRoute

@Serializable
data object AddressListRoute

@Serializable
data object AddressCreateRoute

@Serializable
data class AddressEditRoute(val addressId: Long)
