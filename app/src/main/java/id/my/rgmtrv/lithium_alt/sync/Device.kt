package id.my.rgmtrv.lithium_alt.sync

data class Device(
    @JvmField var id: String? = null,
    @JvmField var isThisDevice: Boolean = false,
    @JvmField var model: String? = null,
    @JvmField var modifiedTimestamp: Long = 0L
)
