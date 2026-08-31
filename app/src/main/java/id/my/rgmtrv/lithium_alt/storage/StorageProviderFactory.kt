package id.my.rgmtrv.lithium_alt.storage

import android.content.Context
import id.my.rgmtrv.lithium_alt.storage.s3.S3StorageProvider

object StorageProviderFactory {

    @JvmStatic
    fun getProvider(context: Context, uriOrPath: String): StorageProvider {
        return when {
            uriOrPath.startsWith("s3://") -> {
                val configId = extractConfigId(uriOrPath)
                val config = CloudStorageRepository.getConfigById(context, configId)
                    ?: throw IllegalArgumentException("Cloud storage config not found for id: $configId (URI: $uriOrPath)")
                S3StorageProvider(config)
            }
            uriOrPath.startsWith("content://") -> {
                SafStorageProvider(context)
            }
            else -> {
                LocalStorageProvider()
            }
        }
    }

    @JvmStatic
    fun getProvider(config: CloudStorageConfig): StorageProvider {
        return when (config.type) {
            StorageSourceType.S3 -> S3StorageProvider(config)
            else -> throw UnsupportedOperationException("Unsupported cloud storage type: ${config.type}")
        }
    }

    private fun extractConfigId(uri: String): Long {
        val afterScheme = uri.removePrefix("s3://")
        val slash = afterScheme.indexOf('/')
        val idStr = if (slash >= 0) afterScheme.substring(0, slash) else afterScheme
        return idStr.toLongOrNull() ?: throw IllegalArgumentException("Invalid S3 URI format: $uri")
    }
}
