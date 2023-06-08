package tutorials.common;

import com.dermalog.biometricpassportsdk.utils.BufferedImageUtil;
import com.dermalog.biometricpassportsdk.wrapped.BitmapInfoHeaderData;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;

public class TutorialSaver {

    public static SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy_MM_dd_HH_mm_ss_SS");

    private static File saveFolder = new File("TutorialSaver");

    public static void setSaveFolder(File folder) {
        if (null != folder && folder.isDirectory()) {
            saveFolder = folder;
        }
        throw new IllegalArgumentException("Given File " + folder + " must be a Folder!");
    }

    private static void checkSaveFolder() throws IOException {
        if(!saveFolder.exists()){
            if(!saveFolder.mkdirs())
                throw new IOException("Unable to create directory: "+saveFolder.toString());
        }
    }


    public static File writeBytes(String name, byte[] bytes, String suffix) throws IOException {
        checkSaveFolder();
        File f = new File(saveFolder, name + "_" + DATE_FORMAT.format(new Date()) + suffix);
        writeBytes(f, bytes);
        return f;
    }

    static void writeBytes(File file, byte[] data) throws IOException {
        FileOutputStream fos = new FileOutputStream(file);
        try {
            fos.write(data);
        } finally {
            fos.close();
        }
    }

    public static File writeBitmapBytes(String name, byte[] bytes) throws IOException {
        return writeBytes(name, bytes, ".bmp");
    }

    public static File writeBitmapInfoHeaderData(String name, BitmapInfoHeaderData data) throws IOException {
        byte[] bitmapFile = BufferedImageUtil.bytesFromInfoHeader(data);
        File f = writeBitmapBytes(name, bitmapFile);
        ConsolePrinter.print("Bitmap written to: " + f.getAbsolutePath());
        return f;
    }

    public static File writeBitmapInfoHeaderData(String subFolder, String name, BitmapInfoHeaderData data) throws IOException {
        checkSaveFolder();
        File dir = new File(saveFolder, subFolder);
        if (dir.exists()) {
            if (!dir.isDirectory())
                throw new IOException("path exists");
        } else {
            dir.mkdirs();
        }

        //convert BitmapInfoHeaderData to Bitmap file
        byte[] bitmapFile = BufferedImageUtil.bytesFromInfoHeader(data);

        //save file
        File f = new File(dir, name + ".bmp");
        writeBytes(f, bitmapFile);
        ConsolePrinter.print("Bitmap written to: " + f.getAbsolutePath());
        return f;
    }

    public static String createSubFolderName() {
        return DATE_FORMAT.format(new Date());
    }
}
