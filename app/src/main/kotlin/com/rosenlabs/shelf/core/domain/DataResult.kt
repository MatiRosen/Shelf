package com.rosenlabs.shelf.core.domain

/** The result of reading data that can fail: the value, or why it could not be read. */
sealed interface DataResult<out T> {
    data class Success<out T>(val value: T) : DataResult<T>
    data class Failure(val error: DataError) : DataResult<Nothing>
}

/** Why data could not be read from the network, or stored. */
enum class DataError {
    /** No connection, or the server did not answer in time. */
    NO_CONNECTION,

    /** The server answered with an error or with something the app cannot read, or the app could not store it. */
    UNEXPECTED,
}
