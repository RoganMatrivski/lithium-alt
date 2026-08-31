package id.my.rgmtrv.lithium_alt.fonts

data class Font(
    @JvmField var name: String?,
    @JvmField var regular: String?,
    @JvmField var bold: String?,
    @JvmField var italic: String?,
    @JvmField var boldItalic: String?,
    @JvmField var scripts: Int
) {
    override fun equals(other: Any?): Boolean {
        if (other is Font) {
            return other.name == this.name
        }
        return false
    }

    override fun hashCode(): Int {
        return name?.hashCode() ?: 0
    }
}
