import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream;

import java.io.BufferedInputStream;
import java.io.FileInputStream;
import java.nio.file.Paths;

public class ZipEntryDebug {
    public static void main(String[] args) throws Exception {
        try (ZipArchiveInputStream zis = new ZipArchiveInputStream(new BufferedInputStream(new FileInputStream(args[0])))) {
            ZipArchiveEntry entry;
            while ((entry = zis.getNextZipEntry()) != null) {
                String entryName = entry.getName().replace("\\", "/");
                while (entryName.startsWith("/")) {
                    entryName = entryName.substring(1);
                }
                boolean abs = Paths.get(entryName).isAbsolute();
                boolean up = entryName.contains("../") || entryName.contains("..\\") || entryName.equals("..");
                System.out.println(entry.getName() + " | normalized=" + entryName + " | abs=" + abs + " | up=" + up);
            }
        }
    }
}
