package id.my.rgmtrv.lithium_alt.util;

import java.io.IOException;
import java.io.InputStream;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class ZipFileCompat {
    private String mRootPath;
    private ZipFile mZipFile;

    public ZipFileCompat(String str) throws IOException {
        ZipFile zipFile = new ZipFile(str);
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
        this.mZipFile.close();
    }

    public String getName() {
        return this.mZipFile.getName();
    }
}
