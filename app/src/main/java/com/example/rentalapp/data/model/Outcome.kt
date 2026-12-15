package com.example.rentalapp.data.model

/** Result of a repository operation. Expected failures are returned as [Failure], not thrown. */
sealed interface Outcome<out T> {
    data class Success<out T>(val value: T) : Outcome<T>

    data class Failure(val error: DataError) : Outcome<Nothing>
}

/** Expected data failures. The UI layer maps each one to a string resource. */
enum class DataError {
    /** No record has the requested id. */
    NOT_FOUND,
}
