package id.my.rgmtrv.lithium_alt.exceptions

open class BookLoadException @JvmOverloads constructor(
    message: String? = null,
    cause: Throwable? = null
) : Exception(message, cause) {
    constructor(cause: Throwable?) : this(null, cause)

    companion object {
        private const val serialVersionUID = 1L
    }
}
