package id.my.rgmtrv.lithium_alt.util;

import android.content.Context;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import id.my.rgmtrv.lithium_alt.App;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class ZipFileCompat {
    private String mRootPath = "";
    private ZipFile mZipFile;
    private ParcelFileDescriptor mPfd;
    private File mTempFile;
    private String mName;

    public ZipFileCompat(String str) throws IOException {
        this.mName = str;
        if (str.startsWith("content://")) {
            Context context = App.getAppContext();
            if (context == null) {
                throw new IOException("Context not initialized to open URI: " + str);
            }
            openFromUri(context, Uri.parse(str));
        } else {
            init(new ZipFile(str));
        }
    }

    public ZipFileCompat(Context context, Uri uri) throws IOException {
        this.mName = uri.toString();
        openFromUri(context, uri);
    }

    public ZipFileCompat(File file) throws IOException {
        this.mName = file.getAbsolutePath();
        init(new ZipFile(file));
    }

    private void openFromUri(Context context, Uri uri) throws IOException {
        try {
            ParcelFileDescriptor pfd = context.getContentResolver().openFileDescriptor(uri, "r");
            if (pfd != null) {
                File procFd = new File("/proc/self/fd/" + pfd.getFd());
                try {
                    ZipFile zf = new ZipFile(procFd);
                    this.mPfd = pfd;
                    init(zf);
                    return;
                } catch (Exception ignored) {
                    // Fallback to cache file below
                }
            }
        } catch (Exception ignored) {
        }

        File tempFile = File.createTempFile("book_", ".epub", context.getCacheDir());
        try (InputStream in = context.getContentResolver().openInputStream(uri);
             FileOutputStream out = new FileOutputStream(tempFile)) {
            if (in == null) {
                throw new FileNotFoundException("Unable to open stream for URI: " + uri);
            }
            byte[] buffer = new byte[65536];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
        }
        this.mTempFile = tempFile;
        init(new ZipFile(tempFile));
    }

    private void init(ZipFile zipFile) {
        this.mZipFile = zipFile;
        this.mRootPath = "";
        Enumeration<? extends ZipEntry> enumerationEntries = zipFile.entries();
        if (enumerationEntries.hasMoreElements()) {
            ZipEntry zipEntryNextElement = enumerationEntries.nextElement();
            if (zipEntryNextElement.isDirectory()) {
                boolean z = true;
                while (enumerationEntries.hasMoreElements()) {
                    if (!enumerationEntries.nextElement().getName().startsWith(zipEntryNextElement.getName())) {
                        z = false;
                        break;
                    }
                }
                if (z) {
                    this.mRootPath = zipEntryNextElement.getName();
                }
            }
        }
    }

    public ZipEntry getEntryFromRoot(String str) {
        return this.mZipFile.getEntry(this.mRootPath + str);
    }

    public InputStream getInputStream(ZipEntry zipEntry) throws IOException {
        return this.mZipFile.getInputStream(zipEntry);
    }

    public void close() throws IOException {
        try {
            if (this.mZipFile != null) {
                this.mZipFile.close();
            }
        } finally {
            if (this.mPfd != null) {
                try {
                    this.mPfd.close();
                } catch (IOException ignored) {}
                this.mPfd = null;
            }
            if (this.mTempFile != null && this.mTempFile.exists()) {
                this.mTempFile.delete();
                this.mTempFile = null;
            }
        }
    }

    public String getName() {
        return this.mName != null ? this.mName : (this.mZipFile != null ? this.mZipFile.getName() : "");
    }
}
