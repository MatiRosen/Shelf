package com.rosenlabs.shelf.feature.catalog.domain.model

/**
 * What the catalog shows around the products of a query: the [categories] of every cached product, sorted, how many
 * products are cached ([catalogSize]) and how many match ([matchCount]).
 */
data class CatalogOverview(val categories: List<String>, val catalogSize: Int, val matchCount: Int)
