package id.my.rgmtrv.lithium_alt.book

class Rendition {
    @JvmField var flowStyle: Int = 0
    @JvmField var layoutStyle: Int = 0

    constructor() {
        this.layoutStyle = 0
        this.flowStyle = 0
    }

    constructor(rendition: Rendition) {
        this.layoutStyle = rendition.layoutStyle
        this.flowStyle = rendition.flowStyle
    }

    constructor(layoutStyle: Int, flowStyle: Int) {
        this.layoutStyle = layoutStyle
        this.flowStyle = flowStyle
    }

    fun extend(rendition: Rendition?) {
        if (rendition == null) {
            return
        }
        val l = rendition.layoutStyle
        if (l != 0) {
            this.layoutStyle = l
        }
        val f = rendition.flowStyle
        if (f != 0) {
            this.flowStyle = f
        }
    }

    val isFixedLayout: Boolean
        get() = this.layoutStyle == LAYOUT_FIXED

    companion object {
        const val FLOW_PAGED = 1
        const val FLOW_SCROLLED = 2
        const val LAYOUT_FIXED = 2
        const val LAYOUT_REFLOW = 1
        const val UNSPECIFIED = 0

        @JvmStatic
        fun withLayoutStyle(layoutStyle: Int): Rendition {
            return Rendition().apply { this.layoutStyle = layoutStyle }
        }

        @JvmStatic
        fun withFlowStyle(flowStyle: Int): Rendition {
            return Rendition().apply { this.flowStyle = flowStyle }
        }
    }
}
