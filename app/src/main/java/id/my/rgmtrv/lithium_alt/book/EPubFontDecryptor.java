package id.my.rgmtrv.lithium_alt.book;

import android.util.Log;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

public class EPubFontDecryptor {
    private byte[] mKey;
    private int mStop;

    public void setKey(byte[] bArr) {
        this.mKey = bArr;
    }

    public void setStop(int i) {
        this.mStop = i;
    }

    public boolean isValid() {
        return (this.mKey == null || this.mStop == 0) ? false : true;
    }

    public InputStream decrypt(InputStream inputStream) {
        if (this.mKey == null || this.mStop == 0) {
            throw new IllegalStateException("Key and stop must be specified first.");
        }
        return new DecryptingInputStream(inputStream);
    }

    
    public int transform(int i, long j) {
        byte[] bArr = this.mKey;
        return i ^ (bArr[(int) (j % ((long) bArr.length))] & 0xFF);
    }

    private class DecryptingInputStream extends FilterInputStream {
        private static final String TAG = "DecryptingInputStream";
        private long mPos;

        @Override // java.io.FilterInputStream, java.io.InputStream
        public boolean markSupported() {
            return false;
        }

        DecryptingInputStream(InputStream inputStream) {
            super(inputStream);
        }

        @Override // java.io.FilterInputStream, java.io.InputStream
        public synchronized int read() throws IOException {
            int iTransform = super.read();
            if (iTransform == -1) {
                return -1;
            }
            if (this.mPos < EPubFontDecryptor.this.mStop) {
                iTransform = EPubFontDecryptor.this.transform(iTransform, this.mPos);
            }
            this.mPos++;
            return iTransform;
        }

        @Override // java.io.FilterInputStream, java.io.InputStream
        public synchronized int read(byte[] bArr, int i, int i2) throws IOException {
            int i3 = super.read(bArr, i, i2);
            if (this.mPos < EPubFontDecryptor.this.mStop && i3 != -1) {
                for (int i4 = 0; i4 < i3; i4++) {
                    long j = this.mPos + ((long) i4);
                    if (j < EPubFontDecryptor.this.mStop) {
                        int i5 = i + i4;
                        bArr[i5] = (byte) EPubFontDecryptor.this.transform(bArr[i5], j);
                    }
                }
                this.mPos += (long) i3;
                return i3;
            }
            return i3;
        }

        @Override // java.io.FilterInputStream, java.io.InputStream
        public synchronized long skip(long j) throws IOException {
            long jSkip;
            jSkip = super.skip(j);
            this.mPos += jSkip;
            return jSkip;
        }

        @Override // java.io.FilterInputStream, java.io.InputStream
        public synchronized void mark(int i) {
            Log.e(TAG, "Unsupported mark() called.");
        }

        @Override // java.io.FilterInputStream, java.io.InputStream
        public synchronized void reset() {
            Log.e(TAG, "Unsupported reset() called.");
        }
    }
}
