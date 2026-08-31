package id.my.rgmtrv.lithium_alt.storage

import java.io.Serializable

data class RemoteBookItem(
    val uriOrPath: String,
    val relativePath: String,
    val name: String,
    val size: Long,
    val lastModified: Long,
    val eTagOrHash: String? = null
) : Serializable {
    companion object {
        private const val serialVersionUID = 1L
    }
}
