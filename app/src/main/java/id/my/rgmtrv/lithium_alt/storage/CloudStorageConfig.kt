package id.my.rgmtrv.lithium_alt.storage

import java.io.Serializable

data class CloudStorageConfig(
    val id: Long = 0,
    val name: String,
    val type: StorageSourceType = StorageSourceType.S3,
    val endpoint: String? = null,        // e.g. "https://s3.amazonaws.com" or "https://<account>.r2.cloudflarestorage.com"
    val region: String = "us-east-1",
    val bucket: String,
    val prefix: String = "",            // e.g. "books/"
    val accessKey: String,
    val secretKey: String,
    val pathStyle: Boolean = false,      // true for MinIO / IP endpoints
    val createdDate: Long = System.currentTimeMillis(),
    val lastSyncDate: Long = 0L
) : Serializable {

    val rootUri: String
        get() {
            val cleanPrefix = prefix.trim().removePrefix("/").removeSuffix("/")
            return if (cleanPrefix.isEmpty()) {
                "${type.name.lowercase()}://$id/"
            } else {
                "${type.name.lowercase()}://$id/$cleanPrefix/"
            }
        }

    val displaySummary: String
        get() {
            val prefixPart = if (prefix.isNotBlank()) "/$prefix" else ""
            return when {
                endpoint.isNullOrBlank() -> "s3://$bucket$prefixPart ($region)"
                else -> "$endpoint/$bucket$prefixPart"
            }
        }

    companion object {
        private const val serialVersionUID = 1L
    }
}
