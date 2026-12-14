package com.rosenlabs.shelf.feature.catalog.domain

import com.rosenlabs.shelf.feature.exchangerate.domain.toArs
import javax.inject.Inject

/** A page of a snapshot's products, priced in pesos with the snapshot's rate. */
class GetCatalogPageUseCase @Inject constructor(private val products: ProductRepository) {

    suspend operator fun invoke(snapshot: CatalogSnapshot, offset: Int, limit: Int): List<PricedProduct> =
        products.find(snapshot.query, offset, limit).map { PricedProduct(it, snapshot.rate.toArs(it.price)) }
}
