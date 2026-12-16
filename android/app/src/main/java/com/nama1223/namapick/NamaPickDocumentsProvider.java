package com.nama1223.namapick;

import android.database.Cursor;
import android.database.MatrixCursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Point;
import android.os.CancellationSignal;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.provider.DocumentsContract;
import android.provider.DocumentsProvider;
import android.webkit.MimeTypeMap;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;

public class NamaPickDocumentsProvider extends DocumentsProvider {
    private static final String[] ROOT_PROJECTION = {
        DocumentsContract.Root.COLUMN_ROOT_ID,
        DocumentsContract.Root.COLUMN_DOCUMENT_ID,
        DocumentsContract.Root.COLUMN_TITLE,
        DocumentsContract.Root.COLUMN_FLAGS,
        DocumentsContract.Root.COLUMN_MIME_TYPES,
        DocumentsContract.Root.COLUMN_ICON
    };
    private static final String[] DOC_PROJECTION = {
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_FLAGS,
        DocumentsContract.Document.COLUMN_SIZE,
        DocumentsContract.Document.COLUMN_LAST_MODIFIED
    };

    private File rootDir() {
        return Environment.getExternalStorageDirectory();
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Cursor queryRoots(String[] projection) {
        MatrixCursor result = new MatrixCursor(projection != null ? projection : ROOT_PROJECTION);
        MatrixCursor.RowBuilder row = result.newRow();
        row.add(DocumentsContract.Root.COLUMN_ROOT_ID, "namapick");
        row.add(DocumentsContract.Root.COLUMN_DOCUMENT_ID, rootDir().getAbsolutePath());
        row.add(DocumentsContract.Root.COLUMN_TITLE, "NamaPick");
        row.add(DocumentsContract.Root.COLUMN_FLAGS, DocumentsContract.Root.FLAG_SUPPORTS_IS_CHILD);
        row.add(DocumentsContract.Root.COLUMN_MIME_TYPES, "image/*\nvideo/*");
        row.add(DocumentsContract.Root.COLUMN_ICON, R.mipmap.ic_launcher);
        return result;
    }

    private String mimeOf(File f) {
        if (f.isDirectory()) return DocumentsContract.Document.MIME_TYPE_DIR;
        String name = f.getName();
        int dot = name.lastIndexOf('.');
        if (dot < 0) return "application/octet-stream";
        String ext = name.substring(dot + 1).toLowerCase(Locale.ROOT);
        String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
        return mime != null ? mime : "application/octet-stream";
    }

    private boolean isMedia(File f) {
        String m = mimeOf(f);
        return m.startsWith("image/") || m.startsWith("video/");
    }

    private void addDoc(MatrixCursor result, File f) {
        MatrixCursor.RowBuilder row = result.newRow();
        row.add(DocumentsContract.Document.COLUMN_DOCUMENT_ID, f.getAbsolutePath());
        row.add(DocumentsContract.Document.COLUMN_DISPLAY_NAME, f.getName());
        row.add(DocumentsContract.Document.COLUMN_MIME_TYPE, mimeOf(f));
        int flags = 0;
        if (!f.isDirectory() && mimeOf(f).startsWith("image/")) {
            flags |= DocumentsContract.Document.FLAG_SUPPORTS_THUMBNAIL;
        }
        row.add(DocumentsContract.Document.COLUMN_FLAGS, flags);
        row.add(DocumentsContract.Document.COLUMN_SIZE, f.isDirectory() ? null : f.length());
        row.add(DocumentsContract.Document.COLUMN_LAST_MODIFIED, f.lastModified());
    }

    @Override
    public Cursor queryDocument(String documentId, String[] projection) throws FileNotFoundException {
        MatrixCursor result = new MatrixCursor(projection != null ? projection : DOC_PROJECTION);
        addDoc(result, new File(documentId));
        return result;
    }

    @Override
    public Cursor queryChildDocuments(String parentDocumentId, String[] projection, String sortOrder) throws FileNotFoundException {
        MatrixCursor result = new MatrixCursor(projection != null ? projection : DOC_PROJECTION);
        File parent = new File(parentDocumentId);
        File[] children = parent.listFiles();
        if (children == null) return result;
        Arrays.sort(children, new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                if (a.isDirectory() != b.isDirectory()) return a.isDirectory() ? -1 : 1;
                return Long.compare(b.lastModified(), a.lastModified());
            }
        });
        for (File child : children) {
            if (child.getName().startsWith(".")) continue;
            if (child.isDirectory()) {
                // Only show folders that contain media somewhere shallow, or top-level folders
                addDoc(result, child);
            } else if (isMedia(child)) {
                addDoc(result, child);
            }
        }
        return result;
    }

    @Override
    public ParcelFileDescriptor openDocument(String documentId, String mode, CancellationSignal signal) throws FileNotFoundException {
        File f = new File(documentId);
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public android.content.res.AssetFileDescriptor openDocumentThumbnail(String documentId, Point sizeHint, CancellationSignal signal) throws FileNotFoundException {
        File f = new File(documentId);
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
            int sample = 1;
            int target = Math.max(sizeHint.x, sizeHint.y);
            if (target <= 0) target = 256;
            while (Math.max(opts.outWidth, opts.outHeight) / (sample * 2) >= target) sample *= 2;
            opts.inJustDecodeBounds = false;
            opts.inSampleSize = sample;
            Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
            if (bmp == null) throw new FileNotFoundException(documentId);
            File tmp = new File(getContext().getCacheDir(), "doc-thumb-" + Math.abs(documentId.hashCode()) + ".jpg");
            java.io.FileOutputStream os = new java.io.FileOutputStream(tmp);
            bmp.compress(Bitmap.CompressFormat.JPEG, 80, os);
            os.close();
            return new android.content.res.AssetFileDescriptor(
                ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY), 0, tmp.length());
        } catch (IOException e) {
            throw new FileNotFoundException(documentId);
        }
    }

    @Override
    public boolean isChildDocument(String parentDocumentId, String documentId) {
        return documentId.startsWith(parentDocumentId);
    }
}
