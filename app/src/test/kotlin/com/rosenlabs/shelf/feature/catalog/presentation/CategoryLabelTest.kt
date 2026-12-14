package com.rosenlabs.shelf.feature.catalog.presentation

import com.rosenlabs.shelf.R
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryLabelTest {

    @Test
    fun `FakeStore's categories have translated names`() {
        assertEquals(CategoryLabel.Known(R.string.category_electronics), categoryLabel("electronics"))
        assertEquals(CategoryLabel.Known(R.string.category_jewelery), categoryLabel("jewelery"))
        assertEquals(CategoryLabel.Known(R.string.category_mens_clothing), categoryLabel("men's clothing"))
        assertEquals(CategoryLabel.Known(R.string.category_womens_clothing), categoryLabel("women's clothing"))
    }

    @Test
    fun `an unknown category shows its slug, capitalized`() {
        assertEquals(CategoryLabel.Unknown("Home goods"), categoryLabel("home goods"))
    }
}
