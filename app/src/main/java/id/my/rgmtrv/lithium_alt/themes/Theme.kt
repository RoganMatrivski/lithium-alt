package id.my.rgmtrv.lithium_alt.themes

data class Theme(
    @JvmField var id: Long = 0,
    @JvmField var name: String? = null,
    @JvmField var backgroundColor: Int = 0,
    @JvmField var textColor: Int = 0,
    @JvmField var linkColor: Int = 0,
    @JvmField var darkChrome: Boolean = false,
    @JvmField var builtin: Boolean = false,
    @JvmField var bgIsDark: Boolean = false
) {
    override fun toString(): String {
        return name ?: ""
    }
}
