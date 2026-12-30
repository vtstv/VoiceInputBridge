// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

// Only the system installer receives a temporary read grant for one verified APK.
public final class UpdateFile extends ContentProvider {
  public static final String MIME = "application/vnd.android.package-archive";

  public static Uri uri(Context context, File apk) {
    return new Uri.Builder().scheme("content").authority(context.getPackageName() + ".updates")
        .appendPath(apk.getName()).build();
  }

  private File resolve(Uri uri) {
    String name = uri.getLastPathSegment();
    if (name == null || !name.matches("update-[0-9a-f]{64}[.]apk")) throw new SecurityException();
    File file = new File(getContext().getCacheDir(), name);
    if (!uri.equals(uri(getContext(), file))) throw new SecurityException();
    return file;
  }

  public boolean onCreate() { return true; }
  public String getType(Uri uri) { return MIME; }

  public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
    if (!"r".equals(mode)) throw new SecurityException();
    return ParcelFileDescriptor.open(resolve(uri), ParcelFileDescriptor.MODE_READ_ONLY);
  }

  public Cursor query(Uri uri, String[] columns, String selection, String[] args, String order) {
    File file = resolve(uri);
    if (columns == null) columns = new String[] {OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
    MatrixCursor cursor = new MatrixCursor(columns);
    MatrixCursor.RowBuilder row = cursor.newRow();
    for (String column : columns) {
      if (OpenableColumns.DISPLAY_NAME.equals(column)) row.add(file.getName());
      else if (OpenableColumns.SIZE.equals(column)) row.add(file.length());
      else row.add(null);
    }
    return cursor;
  }

  public int delete(Uri uri, String s, String[] a) { throw new UnsupportedOperationException(); }
  public int update(Uri uri, ContentValues v, String s, String[] a) { throw new UnsupportedOperationException(); }
  public Uri insert(Uri uri, ContentValues v) { throw new UnsupportedOperationException(); }
}
