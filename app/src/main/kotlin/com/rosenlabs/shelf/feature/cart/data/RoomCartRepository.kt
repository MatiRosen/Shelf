package com.rosenlabs.shelf.feature.cart.data

import android.database.sqlite.SQLiteException
import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.domain.DataResult
import com.rosenlabs.shelf.feature.cart.data.local.CartDatabase
import com.rosenlabs.shelf.feature.cart.domain.model.CartItem
import com.rosenlabs.shelf.feature.cart.domain.repository.CartRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Keeps the cart in Room, its single source of truth (CLAUDE.md rule 12). Nothing goes to the network: FakeStore does
 * not store carts.
 *
 * Repository pattern (Martin Fowler, Patterns of Enterprise Application Architecture), see docs/design-patterns.md.
 */
class RoomCartRepository @Inject constructor(database: CartDatabase) : CartRepository {

    private val dao = database.cartDao()

    override fun observeItems(): Flow<List<CartItem>> = dao.observeAll().map { items -> items.map { it.toDomain() } }

    override suspend fun update(productId: Int, change: (CartItem?) -> CartItem?): DataResult<CartItem?> = storing {
        dao.update(productId) { entity -> change(entity?.toDomain())?.toEntity() }?.toDomain()
    }

    override suspend fun clear(): DataResult<Unit> = storing { dao.clear() }

    /** A write Room refuses (a full disk) is an unexpected error, as in the catalog. */
    private inline fun <T> storing(write: () -> T): DataResult<T> =
        try {
            DataResult.Success(write())
        } catch (expected: SQLiteException) {
            DataResult.Failure(DataError.UNEXPECTED)
        }
}
