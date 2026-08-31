package id.my.rgmtrv.lithium_alt.exceptions

class BookNotFoundException @JvmOverloads constructor(
    cause: Throwable? = null
) : BookLoadException(cause) {
    companion object {
        private const val serialVersionUID = 1L
    }
}
