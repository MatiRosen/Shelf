package com.rosenlabs.shelf.feature.cart.data

import android.database.sqlite.SQLiteFullException
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.feature.cart.data.local.CartDao
import com.rosenlabs.shelf.feature.cart.data.local.CartDatabase
import com.rosenlabs.shelf.feature.cart.data.local.FailingCartDao
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomCartRepositoryTest {

    private val database = object : CartDatabase {
        override fun cartDao(): CartDao = FailingCartDao(SQLiteFullException("disk full"))
    }

    @Test
    fun `a write Room refuses is an unexpected error, not an exception`() = runTest {
        val repository = RoomCartRepository(database)

        assertEquals(DataResult.Failure(DataError.UNEXPECTED), repository.update(1) { null })
        assertEquals(DataResult.Failure(DataError.UNEXPECTED), repository.clear())
    }
}
