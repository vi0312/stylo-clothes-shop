package com.stylo.shop.feature.catalog.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stylo.shop.core.network.ApiError
import com.stylo.shop.core.network.ApiResult
import com.stylo.shop.core.ui.UiState
import com.stylo.shop.feature.cart.data.CartRepository
import com.stylo.shop.feature.catalog.data.CatalogRepository
import com.stylo.shop.feature.catalog.model.ProductDetail
import com.stylo.shop.feature.catalog.model.ProductImage
import com.stylo.shop.feature.catalog.model.ProductVariant
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SizeItemState(
    val size: String,
    val isAvailable: Boolean,
    val stock: Int,
)

data class ProductDetailUiState(
    val productState: UiState<ProductDetail> = UiState.Loading,
    val selectedColor: String? = null,
    val selectedSize: String? = null,
    val selectedVariant: ProductVariant? = null,
    val availableColors: List<String> = emptyList(),
    val availableSizes: List<SizeItemState> = emptyList(),
    /** Images for the selected colour: its own image first, then shared images, deduplicated. */
    val galleryImages: List<ProductImage> = emptyList(),
    val stock: Int = 0,
    val isOutOfStock: Boolean = false,
    val isCtaEnabled: Boolean = false,
    val currentPrice: Long = 0L,
    val isLowStock: Boolean = false,
    val isAddingToCart: Boolean = false,
    /** Clamped to the selected variant's stock: the server rejects an add that exceeds it. */
    val quantity: Int = 1,
)

sealed interface ProductDetailEffect {
    data object AddedToCart : ProductDetailEffect
    data class AddFailed(val error: ApiError) : ProductDetailEffect
}

@HiltViewModel
class ProductDetailViewModel @Inject constructor(
    private val repository: CatalogRepository,
    private val cartRepository: CartRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val productId: Long = savedStateHandle.get<Long>("productId")
        ?: savedStateHandle.get<String>("productId")?.toLongOrNull()
        ?: 0L

    private val _uiState = MutableStateFlow(ProductDetailUiState())
    val uiState: StateFlow<ProductDetailUiState> = _uiState.asStateFlow()

    private val _effects = Channel<ProductDetailEffect>(Channel.BUFFERED)
    val effects: Flow<ProductDetailEffect> = _effects.receiveAsFlow()

    init {
        loadDetail()
    }

    fun addToCart() {
        val state = _uiState.value
        val variant = state.selectedVariant ?: return
        if (state.isAddingToCart) return

        viewModelScope.launch {
            _uiState.update { it.copy(isAddingToCart = true) }
            when (val result = cartRepository.addItem(variant.id, state.quantity)) {
                is ApiResult.Success -> {
                    _effects.send(ProductDetailEffect.AddedToCart)
                    // The cart now holds those units; the next add starts from one again.
                    _uiState.update { it.copy(quantity = 1) }
                }
                is ApiResult.Failure -> _effects.send(ProductDetailEffect.AddFailed(result.error))
            }
            _uiState.update { it.copy(isAddingToCart = false) }
        }
    }

    fun onIncreaseQuantity() {
        _uiState.update { state ->
            if (state.quantity >= state.stock) state else state.copy(quantity = state.quantity + 1)
        }
    }

    fun onDecreaseQuantity() {
        _uiState.update { state ->
            if (state.quantity <= 1) state else state.copy(quantity = state.quantity - 1)
        }
    }

    fun loadDetail() {
        if (productId <= 0L) return
        viewModelScope.launch {
            _uiState.update { it.copy(productState = UiState.Loading) }
            when (val result = repository.getProductDetail(productId)) {
                is ApiResult.Success -> {
                    val product = result.data
                    val colors = product.variants.map { it.color }.distinct()
                    // Prefer a colour that can actually be bought; the first colour may be sold out.
                    val initialColor = colors.firstOrNull { color ->
                        product.variants.any { it.color == color && it.stock > 0 }
                    } ?: colors.firstOrNull()
                    val sizes = computeSizes(product.variants, initialColor)
                    // Auto-select first in-stock size if any
                    val initialSize = sizes.firstOrNull { it.isAvailable }?.size
                    val initialVariant = findVariant(product.variants, initialColor, initialSize)

                    _uiState.update {
                        computeUiState(
                            product = product,
                            selectedColor = initialColor,
                            selectedSize = initialSize,
                            selectedVariant = initialVariant,
                            availableColors = colors,
                            availableSizes = sizes,
                            requestedQuantity = 1,
                        )
                    }
                }
                is ApiResult.Failure -> {
                    _uiState.update { it.copy(productState = UiState.Error(result.error)) }
                }
            }
        }
    }

    fun onSelectColor(color: String) {
        val product = (_uiState.value.productState as? UiState.Content)?.data ?: return
        val newSizes = computeSizes(product.variants, color)

        // If currently selected size is not available in the new color, select first available size or null
        val currentSize = _uiState.value.selectedSize
        val newSize = if (currentSize != null && newSizes.any { it.size == currentSize && it.isAvailable }) {
            currentSize
        } else {
            newSizes.firstOrNull { it.isAvailable }?.size
        }

        val variant = findVariant(product.variants, color, newSize)

        _uiState.update {
            computeUiState(
                product = product,
                selectedColor = color,
                selectedSize = newSize,
                selectedVariant = variant,
                availableColors = it.availableColors,
                availableSizes = newSizes,
                requestedQuantity = it.quantity,
            )
        }
    }

    fun onSelectSize(size: String) {
        val product = (_uiState.value.productState as? UiState.Content)?.data ?: return
        val color = _uiState.value.selectedColor
        val sizeInfo = _uiState.value.availableSizes.find { it.size == size }
        if (sizeInfo == null || !sizeInfo.isAvailable) return

        val variant = findVariant(product.variants, color, size)

        _uiState.update {
            computeUiState(
                product = product,
                selectedColor = color,
                selectedSize = size,
                selectedVariant = variant,
                availableColors = it.availableColors,
                availableSizes = it.availableSizes,
                requestedQuantity = it.quantity,
            )
        }
    }

    fun onRetry() {
        loadDetail()
    }

    private fun computeSizes(variants: List<ProductVariant>, color: String?): List<SizeItemState> {
        val allSizes = variants.map { it.size }.distinct()
        return allSizes.map { size ->
            val matchingVariant = variants.find {
                (color == null || it.color == color) && it.size == size
            }
            val stock = matchingVariant?.stock ?: 0
            SizeItemState(
                size = size,
                isAvailable = stock > 0,
                stock = stock,
            )
        }
    }

    private fun findVariant(variants: List<ProductVariant>, color: String?, size: String?): ProductVariant? {
        if (color == null || size == null) return null
        return variants.find { it.color == color && it.size == size }
    }

    /**
     * A colour's own image leads, followed by shared images. The same file can back several rows
     * (seeded products reuse one photo for every colour), so identical URLs collapse into one page.
     */
    private fun galleryFor(images: List<ProductImage>, color: String?): List<ProductImage> {
        val colorImages = images.filter { color != null && it.color == color }
        val sharedImages = images.filter { it.color == null }
        val candidates = if (colorImages.isEmpty() && sharedImages.isEmpty()) {
            images
        } else {
            colorImages + sharedImages
        }

        val seenUrls = HashSet<String>(candidates.size)
        return candidates.filter { seenUrls.add(it.url) }
    }

    private fun computeUiState(
        product: ProductDetail,
        selectedColor: String?,
        selectedSize: String?,
        selectedVariant: ProductVariant?,
        availableColors: List<String>,
        availableSizes: List<SizeItemState>,
        requestedQuantity: Int,
    ): ProductDetailUiState {
        val stock = selectedVariant?.stock ?: 0
        val isLowStock = selectedVariant != null && stock in 1..5
        val allSizesOutOfStock = availableSizes.isNotEmpty() && availableSizes.none { it.isAvailable }

        // Copy lives in the screen: the ViewModel only decides the facts.
        val isOutOfStock = allSizesOutOfStock || (selectedVariant != null && stock <= 0)
        val isCtaEnabled = !isOutOfStock && selectedVariant != null && stock > 0
        val price = selectedVariant?.price ?: product.minPrice ?: 0L

        return ProductDetailUiState(
            productState = UiState.Content(product),
            selectedColor = selectedColor,
            selectedSize = selectedSize,
            selectedVariant = selectedVariant,
            availableColors = availableColors,
            availableSizes = availableSizes,
            galleryImages = galleryFor(product.images, selectedColor),
            stock = stock,
            isOutOfStock = isOutOfStock,
            isCtaEnabled = isCtaEnabled,
            currentPrice = price,
            isLowStock = isLowStock,
            quantity = if (stock > 0) requestedQuantity.coerceIn(1, stock) else 1,
        )
    }
}
