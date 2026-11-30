package com.stylo.shop.core.model

/**
 * Capability codes mirror the server's permission matrix. The set a user holds always comes from
 * the API; these constants only name the codes the UI checks, so a renamed server permission fails
 * here instead of silently hiding a screen.
 */
object Permission {
    const val PRODUCT_READ = "PRODUCT_READ"
    const val PRODUCT_WRITE = "PRODUCT_WRITE"
    const val PRODUCT_DELETE = "PRODUCT_DELETE"
    const val TAXONOMY_READ = "TAXONOMY_READ"
    const val TAXONOMY_WRITE = "TAXONOMY_WRITE"
    const val ORDER_READ = "ORDER_READ"
    const val ORDER_WRITE = "ORDER_WRITE"
    const val INVENTORY_READ = "INVENTORY_READ"
    const val INVENTORY_WRITE = "INVENTORY_WRITE"
    const val REPORT_READ = "REPORT_READ"
    const val REPORT_OPERATIONS_READ = "REPORT_OPERATIONS_READ"
    const val USER_READ = "USER_READ"
    const val USER_WRITE = "USER_WRITE"
}
