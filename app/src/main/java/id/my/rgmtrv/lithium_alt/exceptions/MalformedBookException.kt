package id.my.rgmtrv.lithium_alt.exceptions

class MalformedBookException @JvmOverloads constructor(
    message: String? = null,
    cause: Throwable? = null
) : BookLoadException(message, cause) {
    constructor(cause: Throwable?) : this(null, cause)

    companion object {
        private const val serialVersionUID = 1L
    }
}
