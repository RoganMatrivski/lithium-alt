package id.my.rgmtrv.lithium_alt.exceptions

class UnsupportedBookException(message: String?) : BookLoadException(message) {
    companion object {
        private const val serialVersionUID = 1L
    }
}
