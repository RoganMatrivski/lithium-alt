package id.my.rgmtrv.lithium_alt.book

import android.util.Log
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream

class EPubFontDecryptor {
    private var mKey: ByteArray? = null
    private var mStop: Int = 0

    fun setKey(key: ByteArray?) {
        this.mKey = key
    }

    fun setStop(stop: Int) {
        this.mStop = stop
    }

    val isValid: Boolean
        get() = mKey != null && mStop != 0

    fun decrypt(inputStream: InputStream): InputStream {
        val key = mKey
        if (key == null || mStop == 0) {
            throw IllegalStateException("Key and stop must be specified first.")
        }
        return DecryptingInputStream(inputStream)
    }

    fun transform(b: Int, pos: Long): Int {
        val key = mKey ?: return b
        return b xor (key[(pos % key.size).toInt()].toInt() and 0xFF)
    }

    private inner class DecryptingInputStream(inputStream: InputStream) : FilterInputStream(inputStream) {
        private var mPos: Long = 0

        override fun markSupported(): Boolean {
            return false
        }

        @Synchronized
        @Throws(IOException::class)
        override fun read(): Int {
            var b = super.read()
            if (b == -1) {
                return -1
            }
            if (mPos < mStop) {
                b = transform(b, mPos)
            }
            mPos++
            return b
        }

        @Synchronized
        @Throws(IOException::class)
        override fun read(bArr: ByteArray, off: Int, len: Int): Int {
            val count = super.read(bArr, off, len)
            if (mPos < mStop && count != -1) {
                for (i in 0 until count) {
                    val currentPos = mPos + i
                    if (currentPos < mStop) {
                        val index = off + i
                        bArr[index] = transform(bArr[index].toInt() and 0xFF, currentPos).toByte()
                    }
                }
                mPos += count
                return count
            }
            return count
        }

        @Synchronized
        @Throws(IOException::class)
        override fun skip(n: Long): Long {
            val skipped = super.skip(n)
            mPos += skipped
            return skipped
        }

        @Synchronized
        override fun mark(readlimit: Int) {
            Log.e(TAG, "Unsupported mark() called.")
        }

        @Synchronized
        @Throws(IOException::class)
        override fun reset() {
            Log.e(TAG, "Unsupported reset() called.")
        }
    }

    companion object {
        private const val TAG = "DecryptingInputStream"
    }
}
