package id.my.rgmtrv.lithium_alt.util

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.drawable.ColorDrawable
import android.text.TextUtils
import android.view.View
import org.apache.commons.codec.binary.Hex
import org.apache.commons.codec.digest.DigestUtils
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream

object Utils {
    @JvmStatic
    @Throws(IOException::class)
    fun md5Hex(inputStream: InputStream): String {
        return String(Hex.encodeHex(DigestUtils.md5(inputStream)))
    }

    @JvmStatic
    fun dpToPx(context: Context, dp: Int): Int {
        return (dp * context.resources.displayMetrics.density + 0.5f).toInt()
    }

    @JvmStatic
    fun getExtensionFromUrl(str: String?): String? {
        if (str == null) return null
        val cleanUrl = stripHashFromUrl(str)
        val idx = cleanUrl.lastIndexOf(".")
        return if (idx == -1) null else cleanUrl.substring(idx + 1)
    }

    @JvmStatic
    fun stripHashFromUrl(str: String): String {
        val idx = str.indexOf("#")
        return if (idx > -1) str.substring(0, idx) else str
    }

    @JvmStatic
    fun getPathFromUrl(str: String): String {
        val idx = str.lastIndexOf("/")
        return if (idx == -1) "" else str.substring(0, idx + 1)
    }

    @JvmStatic
    fun equalsAnyIgnoreCase(str: String?, vararg candidates: String): Boolean {
        if (str == null) return false
        for (candidate in candidates) {
            if (candidate.equals(str, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    @JvmStatic
    fun normalizePath(str: String): String {
        val parts = str.split("/")
        val list = mutableListOf<String>()
        for (part in parts) {
            if (part == "..") {
                if (list.isNotEmpty()) {
                    list.removeAt(list.size - 1)
                }
            } else if (part != ".") {
                list.add(part)
            }
        }
        return TextUtils.join("/", list)
    }

    @JvmStatic
    fun animateBackgroundToColor(view: View, targetColor: Int) {
        val background = view.background
        val startColor = if (background is ColorDrawable) background.color else 0
        val animator = ValueAnimator.ofObject(ArgbEvaluator(), startColor, targetColor)
        animator.duration = 200L
        animator.addUpdateListener { va ->
            view.setBackgroundColor(va.animatedValue as Int)
        }
        animator.start()
    }

    @JvmStatic
    fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    @JvmStatic
    fun copyFile(source: File, destination: File): Boolean {
        return try {
            FileInputStream(source).use { `in` ->
                FileOutputStream(destination).use { out ->
                    val buf = ByteArray(8192)
                    var len: Int
                    while (`in`.read(buf).also { len = it } > 0) {
                        out.write(buf, 0, len)
                    }
                }
            }
            true
        } catch (e: IOException) {
            e.printStackTrace()
            false
        }
    }
}
