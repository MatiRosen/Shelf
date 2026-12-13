package com.rosenlabs.shelf.feature.catalog.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class CatalogQueryTest {

    private val backpack =
        product(1, "Fjallraven - Foldsack No. 1 Backpack", "men's clothing", "109.95", description = "Cotton bag")
    private val shirt = product(2, "Mens Casual Premium Slim Fit T-Shirts", "men's clothing", "22.3")
    private val bracelet = product(5, "John Hardy Women's Legends Naga Bracelet", "jewelery", "695")
    private val drive = product(9, "WD 2TB Elements Portable External Hard Drive", "electronics", "64")
    private val all = listOf(drive, bracelet, shirt, backpack)

    @Test
    fun `with no search or category every product shows, A to Z`() {
        assertEquals(listOf(backpack, bracelet, shirt, drive), all.matching(CatalogQuery()))
    }

    @Test
    fun `search matches part of the title, ignoring case`() {
        assertEquals(listOf(backpack), all.matching(CatalogQuery(search = "BACKPACK")))
    }

    @Test
    fun `search ignores accents on both sides`() {
        val accented = product(3, "Mochila Fjällräven Kånken")

        assertEquals(listOf(accented), listOf(accented).matching(CatalogQuery(search = "fjallraven")))
        assertEquals(listOf(backpack), listOf(backpack).matching(CatalogQuery(search = "fjällräven")))
    }

    @Test
    fun `search ignores the description`() {
        assertEquals(emptyList<Product>(), all.matching(CatalogQuery(search = "cotton")))
    }

    @Test
    fun `search ignores surrounding spaces`() {
        assertEquals(listOf(drive), all.matching(CatalogQuery(search = "  drive ")))
    }

    @Test
    fun `the category filter keeps that category only`() {
        assertEquals(listOf(backpack, shirt), all.matching(CatalogQuery(category = "men's clothing")))
    }

    @Test
    fun `search and category combine`() {
        assertEquals(listOf(shirt), all.matching(CatalogQuery(search = "slim", category = "men's clothing")))
        assertEquals(emptyList<Product>(), all.matching(CatalogQuery(search = "slim", category = "jewelery")))
    }

    @Test
    fun `Z to A`() {
        assertEquals(
            listOf(drive, shirt, bracelet, backpack),
            all.matching(CatalogQuery(sort = ProductSort.TITLE_DESCENDING)),
        )
    }

    @Test
    fun `lowest price first`() {
        assertEquals(
            listOf(shirt, drive, backpack, bracelet),
            all.matching(CatalogQuery(sort = ProductSort.PRICE_ASCENDING)),
        )
    }

    @Test
    fun `highest price first`() {
        assertEquals(
            listOf(bracelet, backpack, drive, shirt),
            all.matching(CatalogQuery(sort = ProductSort.PRICE_DESCENDING)),
        )
    }

    @Test
    fun `equal prices keep the id order`() {
        val four = product(4, "B", price = "10")
        val three = product(3, "A", price = "10.00")

        assertEquals(
            listOf(three, four),
            listOf(four, three).matching(CatalogQuery(sort = ProductSort.PRICE_ASCENDING)),
        )
    }

    @Test
    fun `the categories are every distinct category, sorted`() {
        assertEquals(listOf("electronics", "jewelery", "men's clothing"), all.categories())
    }
}
