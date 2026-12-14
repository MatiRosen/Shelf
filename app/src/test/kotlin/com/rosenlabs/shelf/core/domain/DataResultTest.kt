package com.rosenlabs.shelf.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class DataResultTest {

    @Test
    fun `map changes a success and keeps a failure`() {
        assertEquals(DataResult.Success(2), DataResult.Success(1).map { it + 1 })
        assertEquals(DataResult.Failure(DataError.UNEXPECTED), DataResult.Failure(DataError.UNEXPECTED).map { 1 })
    }
}
