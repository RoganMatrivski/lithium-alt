package id.my.rgmtrv.lithium_alt.storage

enum class StorageSourceType(val displayName: String) {
    LOCAL("Local Storage"),
    SAF("Folder (SAF)"),
    S3("Amazon S3 / S3-Compatible"),
    WEBDAV("WebDAV (Nextcloud / Owncloud)");

    companion object {
        fun fromString(str: String?): StorageSourceType {
            return entries.firstOrNull { it.name.equals(str, ignoreCase = true) } ?: LOCAL
        }
    }
}
