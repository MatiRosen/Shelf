package com.rosenlabs.shelf.feature.catalog.presentation.list

import androidx.paging.PagingConfig
import androidx.paging.PagingSource.LoadResult
import androidx.paging.testing.TestPager
import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogOverview
import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogQuery
import com.rosenlabs.shelf.feature.catalog.domain.model.CatalogSnapshot
import com.rosenlabs.shelf.feature.catalog.domain.model.product
import com.rosenlabs.shelf.feature.catalog.domain.repository.FakeProductRepository
import com.rosenlabs.shelf.feature.catalog.domain.usecase.GetCatalogPageUseCase
import com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CatalogPagingSourceTest {

    private val products = FakeProductRepository().apply {
        this.products.value = (1..10).map { product(it, title = "Product %02d".format(it)) }
    }
    private val snapshot = CatalogSnapshot(
        query = CatalogQuery(),
        overview = CatalogOverview(listOf("electronics"), catalogSize = 10, matchCount = 10),
        rate = ExchangeRate.Reference(BigDecimal("1650")),
        revision = 0,
    )
    private val config = PagingConfig(pageSize = 3, initialLoadSize = 3, enablePlaceholders = true)

    private fun source() = CatalogPagingSource(snapshot, GetCatalogPageUseCase(products), UnconfinedTestDispatcher()) {
        ProductItem(it.product.id, it.product.title, priceText = "", imageUrl = "")
    }

    private fun LoadResult<Int, ProductItem>?.page() = this as LoadResult.Page<Int, ProductItem>

    @Test
    fun `the first page starts at the top and counts the products after it`() = runTest {
        val page = TestPager(config, source()).refresh().page()

        assertEquals(listOf(1, 2, 3), page.data.map { it.id })
        assertNull(page.prevKey)
        assertEquals(3, page.nextKey)
        assertEquals(0, page.itemsBefore)
        assertEquals(7, page.itemsAfter)
    }

    @Test
    fun `appending reads on from the last loaded product, and the last page has no next key`() = runTest {
        val pager = TestPager(config, source())
        pager.refresh(initialKey = 6)

        val last = pager.append().page()
        assertEquals(listOf(10), last.data.map { it.id })
        assertNull(last.nextKey)
    }

    @Test
    fun `prepending reads the products before the first loaded one`() = runTest {
        val pager = TestPager(config, source())
        pager.refresh(initialKey = 4)

        assertEquals(listOf(2, 3, 4), pager.prepend().page().data.map { it.id })
        val first = pager.prepend().page()
        assertEquals(listOf(1), first.data.map { it.id })
        assertNull(first.prevKey)
    }

    @Test
    fun `a reload starts around the product the user was at`() = runTest {
        val pager = TestPager(config, source())
        pager.refresh(initialKey = 6)

        assertEquals(6, source().getRefreshKey(pager.getPagingState(anchorPosition = 7)))
    }

    @Test
    fun `a fling far away reloads there instead of reading every page on the way`() {
        assertTrue(source().jumpingSupported)
    }
}
