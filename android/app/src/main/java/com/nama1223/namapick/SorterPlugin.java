package com.nama1223.namapick;

import android.content.ContentUris;
import android.content.Context;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.graphics.pdf.PdfDocument;
import android.media.ExifInterface;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.print.PageRange;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
import android.print.PrintManager;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.NotFoundException;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.multi.qrcode.QRCodeMultiReader;
import java.util.EnumMap;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import androidx.core.content.FileProvider;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import android.media.MediaScannerConnection;
import android.media.ThumbnailUtils;
import android.net.Uri;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import android.provider.MediaStore;
import android.provider.Settings;
import android.util.Size;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.text.Normalizer;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@CapacitorPlugin(name = "Sorter")
public class SorterPlugin extends Plugin {
  private static final java.util.concurrent.atomic.AtomicBoolean apkDownloading = new java.util.concurrent.atomic.AtomicBoolean(false);
  private static volatile int apkPct = 0;
  private final ExecutorService pool = Executors.newFixedThreadPool(3);
  private static final Uri IMG = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
  private static final Uri VID = MediaStore.Video.Media.EXTERNAL_CONTENT_URI;

  private static boolean isImg(String n) {
    return n.toLowerCase().matches(".*\\.(jpe?g|png|webp|gif|bmp|heic|heif|avif)$");
  }

  private static boolean isVid(String n) {
    return n.toLowerCase().matches(".*\\.(mp4|mov|m4v|3gp|mkv|webm|avi)$");
  }

  private static boolean isMedia(String n) {
    return isImg(n) || isVid(n);
  }

  private static final Map<String, Long> DURC = new HashMap<>();

  /** 動画の長さ（ミリ秒）。取れなければ 0 */
  private static long videoDur(File f) {
    String k = f.getAbsolutePath() + "|" + f.lastModified();
    Long v = DURC.get(k);
    if (v != null) return v;
    long d = 0;
    MediaMetadataRetriever r = new MediaMetadataRetriever();
    try {
      r.setDataSource(f.getAbsolutePath());
      String s = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
      if (s != null) d = Long.parseLong(s);
    } catch (Exception e) {
    } finally {
      try { r.release(); } catch (Exception e) {}
    }
    DURC.put(k, d);
    return d;
  }

  /** 動画のサムネイル（1秒付近のフレーム） */
  private static Bitmap videoThumb(File f, int sz) {
    MediaMetadataRetriever r = new MediaMetadataRetriever();
    try {
      r.setDataSource(f.getAbsolutePath());
      Bitmap b = r.getFrameAtTime(1000000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
      if (b == null) b = r.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
      if (b == null) return null;
      int w = b.getWidth(), h = b.getHeight();
      double sc = Math.min(1.0, (double) sz / Math.max(w, h));
      if (sc < 1.0) {
        Bitmap s = Bitmap.createScaledBitmap(b, Math.max(1, (int) (w * sc)), Math.max(1, (int) (h * sc)), true);
        if (s != b) b.recycle();
        b = s;
      }
      return b;
    } catch (Exception e) {
      return null;
    } finally {
      try { r.release(); } catch (Exception e) {}
    }
  }

  private static JSObject item(File f) {
    JSObject o = new JSObject();
    o.put("p", f.getAbsolutePath());
    o.put("t", f.lastModified());
    o.put("s", f.length());
    if (isVid(f.getName())) {
      o.put("v", 1);
      o.put("d", videoDur(f));
    }
    return o;
  }

  private static JSArray sorted(File[] fs) {
    JSArray a = new JSArray();
    if (fs != null) {
      Arrays.sort(fs, (x, y) -> Long.compare(y.lastModified(), x.lastModified()));
      for (File f : fs) a.put(item(f));
    }
    return a;
  }

  private static void done(PluginCall c, String k, JSArray a) {
    JSObject r = new JSObject();
    r.put(k, a);
    c.resolve(r);
  }


  /** 画像選択モードで起動されたか */
  @PluginMethod
  public void pickInfo(PluginCall c) {
    Activity a = getActivity();
    Intent i = a != null ? a.getIntent() : null;
    JSObject r = new JSObject();
    boolean pick = i != null && (Intent.ACTION_GET_CONTENT.equals(i.getAction()) || Intent.ACTION_PICK.equals(i.getAction()));
    r.put("pick", pick);
    r.put("multiple", pick && i.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false));
    c.resolve(r);
  }

  /** 選択結果を呼び出し元へ返して終了 */
  @PluginMethod
  public void pickDone(PluginCall c) {
    Activity a = getActivity();
    if (a == null) { c.resolve(); return; }
    JSArray paths = c.getArray("paths");
    ArrayList<Uri> uris = new ArrayList<>();
    try {
      for (int k = 0; k < paths.length(); k++) {
        File f = new File(paths.getString(k));
        Uri uri = FileProvider.getUriForFile(a, a.getPackageName() + ".fileprovider", f);
        uris.add(uri);
        if (a.getCallingPackage() != null)
          a.grantUriPermission(a.getCallingPackage(), uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
      }
    } catch (Exception ignored) {}
    Intent result = new Intent();
    if (uris.size() == 1) {
      result.setData(uris.get(0));
    } else if (!uris.isEmpty()) {
      ClipData clip = new ClipData("NamaPick", new String[]{"image/*"}, new ClipData.Item(uris.get(0)));
      for (int k = 1; k < uris.size(); k++) clip.addItem(new ClipData.Item(uris.get(k)));
      result.setClipData(clip);
      result.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
    }
    result.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    a.setResult(uris.isEmpty() ? Activity.RESULT_CANCELED : Activity.RESULT_OK, result);
    c.resolve();
    a.finish();
  }

  /** 全ファイルアクセスが許可済みか */
  @PluginMethod
  public void access(PluginCall c) {
    JSObject r = new JSObject();
    r.put("ok", Environment.isExternalStorageManager());
    c.resolve(r);
  }

  /** 全ファイルアクセスの許可画面を開く */
  @PluginMethod
  public void requestAccess(PluginCall c) {
    Intent i = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + getContext().getPackageName()));
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    getContext().startActivity(i);
    c.resolve();
  }

  /** ストレージ一覧（内部 / microSD など）。ext=true が外部ストレージ */
  @PluginMethod
  public void vols(PluginCall c) {
    StorageManager sm = (StorageManager) getContext().getSystemService(Context.STORAGE_SERVICE);
    JSArray a = new JSArray();
    for (StorageVolume v : sm.getStorageVolumes()) {
      File d = v.getDirectory();
      if (d == null) continue;
      JSObject o = new JSObject();
      o.put("path", d.getAbsolutePath());
      o.put("label", v.getDescription(getContext()));
      o.put("ext", !v.isPrimary());
      a.put(o);
    }
    done(c, "vols", a);
  }

  /** サブフォルダ名の一覧 */
  @PluginMethod
  public void dirs(PluginCall c) {
    File[] fs = new File(c.getString("p")).listFiles(f -> f.isDirectory() && !f.getName().startsWith("."));
    JSArray a = new JSArray();
    if (fs != null) {
      Arrays.sort(fs, (x, y) -> x.getName().compareToIgnoreCase(y.getName()));
      for (File f : fs) a.put(f.getName());
    }
    done(c, "items", a);
  }

  @PluginMethod
  public void mkdir(PluginCall c) {
    new File(c.getString("p")).mkdirs();
    c.resolve();
  }

  /** SorterTrash内の画像の件数取得 / 完全削除（del=true）。画像以外のファイルは触らない */
  @PluginMethod
  public void trash(PluginCall c) {
    boolean del = c.getBoolean("del", false);
    int n = 0;
    StorageManager sm = (StorageManager) getContext().getSystemService(Context.STORAGE_SERVICE);
    for (StorageVolume v : sm.getStorageVolumes()) {
      File d = v.getDirectory();
      File[] fs = d == null ? null : new File(d, "SorterTrash").listFiles(f -> f.isFile() && isMedia(f.getName()));
      if (fs == null) continue;
      for (File f : fs) {
        if (!del || f.delete()) n++;
      }
    }
    JSObject r = new JSObject();
    r.put("n", n);
    c.resolve(r);
  }

  private Uri uriOf(String p) {
    for (Uri u : new Uri[] {IMG, VID}) {
      try (Cursor q = getContext().getContentResolver().query(u, new String[] {"_id"}, "_data=?", new String[] {p}, null)) {
        if (q != null && q.moveToFirst()) return ContentUris.withAppendedId(u, q.getLong(0));
      }
    }
    return null;
  }

  private static int exifDeg(String p) {
    try {
      int o = new ExifInterface(p).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
      return o == 6 ? 90 : o == 3 ? 180 : o == 8 ? 270 : 0;
    } catch (IOException e) {
      return 0;
    }
  }

  private static Bitmap turn(Bitmap b, int deg) {
    if (deg % 360 == 0) return b;
    Matrix m = new Matrix();
    m.postRotate(deg);
    return Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
  }

  /** 総画素数がmaxPx以下になるよう縮小して読み込む（向きは未補正） */
  private static Bitmap decode(String p, long maxPx) {
    BitmapFactory.Options o = new BitmapFactory.Options();
    o.inJustDecodeBounds = true;
    BitmapFactory.decodeFile(p, o);
    int s = 1;
    while ((long) (o.outWidth / s) * (o.outHeight / s) > maxPx) s *= 2;
    o.inSampleSize = s;
    o.inJustDecodeBounds = false;
    return BitmapFactory.decodeFile(p, o);
  }

  /** 中央の正方形に切り抜いて sz×sz に縮小する（向き補正つき） */
  private static Bitmap decodeSquare(String p, int sz) {
    BitmapFactory.Options o = new BitmapFactory.Options();
    o.inJustDecodeBounds = true;
    BitmapFactory.decodeFile(p, o);
    int side = Math.min(o.outWidth, o.outHeight);
    o.inSampleSize = Math.max(1, side / sz);
    o.inJustDecodeBounds = false;
    Bitmap b = turn(BitmapFactory.decodeFile(p, o), exifDeg(p));
    int w = b.getWidth(), h = b.getHeight(), m = Math.min(w, h);
    Bitmap crop = Bitmap.createBitmap(b, (w - m) / 2, (h - m) / 2, m, m);
    return Bitmap.createScaledBitmap(crop, sz, sz, true);
  }

  /** 画像をシステムクリップボードへコピー（他アプリで貼り付け可能に） */
  @PluginMethod
  public void copyImage(PluginCall c) {
    try {
      String path = c.getString("p");
      Uri u = uriOf(path);
      if (u == null) {
        File f = new File(path);
        if (!f.exists()) { c.reject("ファイルがありません"); return; }
        u = FileProvider.getUriForFile(getContext(), getContext().getPackageName() + ".fileprovider", f);
      }
      ClipboardManager cm = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
      ClipData clip = ClipData.newUri(getContext().getContentResolver(), "image", u);
      cm.setPrimaryClip(clip);
      c.resolve();
    } catch (Exception e) {
      c.reject(String.valueOf(e));
    }
  }

  /** 共有（edit=true なら編集アプリで開く） */
  @PluginMethod
  public void share(PluginCall c) {
    try {
      Uri u = uriOf(c.getString("p"));
      if (u == null) {
        c.reject("メディアに未登録のファイルです");
        return;
      }
      boolean edit = c.getBoolean("edit", false);
      String mime = isVid(c.getString("p")) ? "video/*" : "image/*";
      Intent i = new Intent(edit ? Intent.ACTION_EDIT : Intent.ACTION_SEND);
      if (edit) {
        i.setDataAndType(u, mime);
      } else {
        i.setType(mime);
        i.putExtra(Intent.EXTRA_STREAM, u);
      }
      int fl = Intent.FLAG_GRANT_READ_URI_PERMISSION | (edit ? Intent.FLAG_GRANT_WRITE_URI_PERMISSION : 0);
      i.addFlags(fl);
      Intent ch = Intent.createChooser(i, null);
      ch.addFlags(fl);
      getActivity().startActivity(ch);
      c.resolve();
    } catch (Exception e) {
      c.reject(String.valueOf(e));
    }
  }

  /** 90度単位で回転して上書き（jpg/png/webpのみ。更新日時は維持） */
  @PluginMethod
  public void rotate(PluginCall c) {
    pool.execute(() -> {
      try {
        File f = new File(c.getString("p")), t = new File(f.getPath() + ".tmp");
        String n = f.getName().toLowerCase();
        if (!n.matches(".*\\.(jpe?g|png|webp)$")) throw new IOException("この形式は回転できません");
        long m = f.lastModified();
        Bitmap r = turn(decode(f.getPath(), Long.MAX_VALUE), (exifDeg(f.getPath()) + c.getInt("deg", 90)) % 360);
        Bitmap.CompressFormat fmt = n.endsWith(".png") ? Bitmap.CompressFormat.PNG : n.endsWith(".webp") ? Bitmap.CompressFormat.WEBP_LOSSLESS : Bitmap.CompressFormat.JPEG;
        try (FileOutputStream os = new FileOutputStream(t)) {
          if (!r.compress(fmt, 95, os)) throw new IOException("保存に失敗しました");
        }
        if (!t.renameTo(f)) throw new IOException("上書きできません");
        f.setLastModified(m);
        MediaScannerConnection.scanFile(getContext(), new String[] {f.getPath()}, null, null);
        c.resolve();
      } catch (Throwable e) {
        c.reject(String.valueOf(e));
      }
    });
  }

  /** システムの印刷画面で1枚印刷 */
  @PluginMethod
  public void print(PluginCall c) {
    String p = c.getString("p");
    getActivity().runOnUiThread(() -> {
      try {
        PrintManager pm = (PrintManager) getActivity().getSystemService(Context.PRINT_SERVICE);
        pm.print(new File(p).getName(), new PrintDocumentAdapter() {
          PrintAttributes at;

          @Override
          public void onLayout(PrintAttributes o, PrintAttributes n, CancellationSignal s, LayoutResultCallback cb, Bundle x) {
            at = n;
            cb.onLayoutFinished(new PrintDocumentInfo.Builder("print.pdf").setContentType(PrintDocumentInfo.CONTENT_TYPE_PHOTO).setPageCount(1).build(), true);
          }

          @Override
          public void onWrite(PageRange[] pr, ParcelFileDescriptor d, CancellationSignal s, WriteResultCallback cb) {
            try {
              int w = at.getMediaSize().getWidthMils() * 72 / 1000, h = at.getMediaSize().getHeightMils() * 72 / 1000;
              Bitmap b = turn(decode(p, 8000000L), exifDeg(p));
              float sc = Math.min((w - 72f) / b.getWidth(), (h - 72f) / b.getHeight()), bw = b.getWidth() * sc, bh = b.getHeight() * sc;
              PdfDocument doc = new PdfDocument();
              PdfDocument.Page pg = doc.startPage(new PdfDocument.PageInfo.Builder(w, h, 1).create());
              pg.getCanvas().drawBitmap(b, null, new RectF((w - bw) / 2, (h - bh) / 2, (w + bw) / 2, (h + bh) / 2), null);
              doc.finishPage(pg);
              try (OutputStream os = new FileOutputStream(d.getFileDescriptor())) {
                doc.writeTo(os);
              }
              doc.close();
              cb.onWriteFinished(new PageRange[] {PageRange.ALL_PAGES});
            } catch (Exception e) {
              cb.onWriteFailed(String.valueOf(e));
            }
          }
        }, null);
        c.resolve();
      } catch (Exception e) {
        c.reject(String.valueOf(e));
      }
    });
  }

  /** 画像内のQRコードを読み取る（複数可） */
  @PluginMethod
  public void qr(PluginCall c) {
    pool.execute(() -> {
      try {
        Bitmap b = decode(c.getString("p"), 12000000L);
        int w = b.getWidth(), h = b.getHeight();
        int[] px = new int[w * h];
        b.getPixels(px, 0, w, 0, 0, w, h);
        BinaryBitmap bb = new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(w, h, px)));
        Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        JSArray a = new JSArray();
        try {
          for (Result r : new QRCodeMultiReader().decodeMultiple(bb, hints)) a.put(r.getText());
        } catch (NotFoundException e) {
          // 見つからない場合は空配列を返す
        }
        done(c, "items", a);
      } catch (Throwable e) {
        c.reject(String.valueOf(e));
      }
    });
  }

  /** URLを外部アプリで開く */
  @PluginMethod
  public void open(PluginCall c) {
    try {
      getActivity().startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(c.getString("url"))));
      c.resolve();
    } catch (Exception e) {
      c.reject(String.valueOf(e));
    }
  }

  /** インストール済み APK の版（versionCode / versionName）を返す */
  @PluginMethod
  public void apkInfo(PluginCall c) {
    try {
      android.content.pm.PackageInfo pi = getContext().getPackageManager().getPackageInfo(getContext().getPackageName(), 0);
      JSObject r = new JSObject();
      r.put("code", pi.getLongVersionCode());
      r.put("name", pi.versionName == null ? "" : pi.versionName);
      c.resolve(r);
    } catch (Exception e) {
      c.reject(String.valueOf(e));
    }
  }

  @PluginMethod
  public void apkProgress(PluginCall c) {
    JSObject r = new JSObject();
    r.put("pct", apkPct);
    r.put("busy", apkDownloading.get());
    c.resolve(r);
  }

  /** APK をダウンロードしてシステムのインストーラを開く（自己更新用）。sha があれば SHA-256 を照合する */
  @PluginMethod
  public void installApk(PluginCall c) {
    if (!getContext().getPackageManager().canRequestPackageInstalls()) {
      Intent s = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getContext().getPackageName()));
      s.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      getContext().startActivity(s);
      c.reject("このアプリからのインストール許可が必要です。設定画面で許可してから再試行してください");
      return;
    }

    String url = c.getString("url");
    String sha = c.getString("sha");
    apkPct = 0;
    if (!apkDownloading.compareAndSet(false, true)) {
      c.reject("APKのダウンロードが既に進行中です");
      return;
    }
    pool.execute(() -> {
      try {
        File out = new File(getContext().getCacheDir(), "update.apk");
        java.net.HttpURLConnection conn = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(30000);
        long total = conn.getContentLengthLong();
        long doneBytes = 0;
        int lastPct = -1;
        try (InputStream in = conn.getInputStream(); FileOutputStream os = new FileOutputStream(out)) {
          byte[] b = new byte[1 << 16];
          int r;
          while ((r = in.read(b)) > 0) {
            os.write(b, 0, r);
            doneBytes += r;
            if (total > 0) {
              int pct = (int) (doneBytes * 100 / total);
              if (pct != lastPct) {
                lastPct = pct;
                apkPct = pct;
                JSObject ev = new JSObject();
                ev.put("pct", pct);
                notifyListeners("apkProgress", ev);
              }
            }
          }
        }
        if (sha != null && !sha.isEmpty()) {
          java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
          try (InputStream in = new FileInputStream(out)) {
            byte[] b = new byte[1 << 16];
            int r;
            while ((r = in.read(b)) > 0) md.update(b, 0, r);
          }
          StringBuilder sb = new StringBuilder();
          for (byte x : md.digest()) sb.append(String.format("%02x", x));
          if (!sb.toString().equalsIgnoreCase(sha)) {
            out.delete();
            c.reject("ハッシュが一致しないため中止しました");
            return;
          }
        }
        Uri u = FileProvider.getUriForFile(getContext(), getContext().getPackageName() + ".fileprovider", out);
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(u, "application/vnd.android.package-archive");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        getContext().startActivity(i);
        c.resolve();
      } catch (Exception e) {
        c.reject(String.valueOf(e));
      } finally {
        apkDownloading.set(false);
      }
    });
  }

  @PluginMethod
  public void setOrient(PluginCall c) {
    String m = c.getString("mode", "");
    Activity a = getActivity();
    if (a != null) {
      int o = "landscape".equals(m) ? ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
          : "portrait".equals(m) ? ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
          : ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;
      a.runOnUiThread(() -> a.setRequestedOrientation(o));
    }
    c.resolve();
  }

  /** アプリを終了する */
  @PluginMethod
  public void exit(PluginCall c) {
    getActivity().finish();
    c.resolve();
  }

  /** フォルダ直下の画像（新しい順） */
  @PluginMethod
  public void imgs(PluginCall c) {
    done(c, "items", sorted(new File(c.getString("p")).listFiles(f -> f.isFile() && isMedia(f.getName()))));
  }

  /** 指定パスのうち実在するものを新しい順で返す（保留用） */
  @PluginMethod
  public void stat(PluginCall c) {
    try {
      JSArray ps = c.getArray("ps");
      List<File> l = new ArrayList<>();
      for (int i = 0; i < ps.length(); i++) {
        File f = new File(ps.getString(i));
        if (f.exists()) l.add(f);
      }
      done(c, "items", sorted(l.toArray(new File[0])));
    } catch (Exception e) {
      c.reject(String.valueOf(e));
    }
  }

  /** 全ストレージの最新画像・動画（新しい順に必要な分だけ取得） */
  @PluginMethod
  public void recent(PluginCall c) {
    int n = c.getInt("n", 400), pos = c.getInt("o", 0);
    pool.execute(() -> {
      try {
        // 全件を読み込んで並べ替えると起動が重いので、提供側で新しい順に
        // 必要な件数（pos+n）だけ取得してマージする
        List<String[]> rows = new ArrayList<>();
        int limit = pos + n;
        for (Uri u : new Uri[] {IMG, VID}) {
          Bundle args = new Bundle();
          args.putStringArray(android.content.ContentResolver.QUERY_ARG_SORT_COLUMNS, new String[] {"date_modified"});
          args.putInt(android.content.ContentResolver.QUERY_ARG_SORT_DIRECTION, android.content.ContentResolver.QUERY_SORT_DIRECTION_DESCENDING);
          args.putInt(android.content.ContentResolver.QUERY_ARG_LIMIT, limit);
          try (Cursor q = getContext().getContentResolver().query(u, new String[] {"_data", "date_modified"}, args, null)) {
            while (q != null && q.moveToNext()) {
              String p = q.getString(0);
              if (p != null) rows.add(new String[] {p, String.valueOf(q.getLong(1))});
            }
          } catch (Exception e) {
            // 制限付きクエリが使えない場合は従来の全件取得に落とす
            try (Cursor q = getContext().getContentResolver().query(u, new String[] {"_data", "date_modified"}, null, null, "date_modified DESC")) {
              while (q != null && q.moveToNext()) {
                String p = q.getString(0);
                if (p != null) rows.add(new String[] {p, String.valueOf(q.getLong(1))});
              }
            }
          }
        }
        rows.sort((x, y) -> Long.compare(Long.parseLong(y[1]), Long.parseLong(x[1])));
        JSArray a = new JSArray();
        int i = pos;
        while (i < rows.size() && a.length() < n) {
          File f = new File(rows.get(i)[0]);
          i++;
          if (f.isFile()) a.put(item(f));
        }
        JSObject r = new JSObject();
        r.put("items", a);
        r.put("next", i);
        c.resolve(r);
      } catch (Exception e) {
        c.reject(String.valueOf(e));
      }
    });
  }

  private static String norm(String s) {
    String v = Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
    StringBuilder b = new StringBuilder(v.length());
    for (int i = 0; i < v.length(); i++) {
      char ch = v.charAt(i);
      b.append(ch >= '\u3041' && ch <= '\u3096' ? (char)(ch + 0x60) : ch);
    }
    return b.toString();
  }

  private static List<String> strings(JSArray a) {
    List<String> out = new ArrayList<>();
    if (a != null) for (int i = 0; i < a.length(); i++) {
      try { String s = a.getString(i); if (s != null && !s.isEmpty()) out.add(norm(s)); } catch (Exception ignored) {}
    }
    return out;
  }

  /** 正規化したファイル名・親フォルダ名で検索（新しい順・最大500件） */
  @PluginMethod
  public void search(PluginCall c) {
    JSArray rawTerms = c.getArray("terms");
    List<String> terms = strings(rawTerms), excl = strings(c.getArray("excl"));
    if (rawTerms == null) { String legacy = c.getString("q", ""); if (!legacy.trim().isEmpty()) terms.add(norm(legacy.trim())); }
    boolean inFolder = c.getBoolean("inFolder", true), inName = c.getBoolean("inName", true);
    String types = c.getString("types", "all"), scope = c.getString("scope", "all"), dir = c.getString("dir");
    pool.execute(() -> {
      List<String[]> rows = new ArrayList<>();
      List<Uri> uris = new ArrayList<>();
      if (!"vid".equals(types)) uris.add(IMG);
      if (!"img".equals(types)) uris.add(VID);
      List<String> roots = new ArrayList<>();
      StorageManager sm = (StorageManager)getContext().getSystemService(Context.STORAGE_SERVICE);
      for (StorageVolume v : sm.getStorageVolumes()) { File root = v.getDirectory(); if (root != null) roots.add(root.getAbsolutePath()); }
      for (Uri u : uris) {
        try (Cursor q = getContext().getContentResolver().query(u, new String[] {"_data", "date_modified"}, null, null, null)) {
          while (q != null && q.moveToNext()) {
            String p = q.getString(0);
            if (p == null || ("dir".equals(scope) && (dir == null || !p.startsWith(dir.endsWith("/") ? dir : dir + "/")))) continue;
            File f = new File(p); String name = norm(f.getName()), parent = f.getParent();
            String relParent = parent == null ? "" : parent;
            for (String root : roots) if (relParent.equals(root)) { relParent = ""; break; } else if (relParent.startsWith(root + "/")) { relParent = relParent.substring(root.length() + 1); break; }
            String folder = norm(relParent);
            String target = (inName ? name : "") + "\n" + (inFolder ? folder : "");
            boolean ok = true;
            for (String term : terms) if (!target.contains(term)) { ok = false; break; }
            if (ok) for (String term : excl) if (target.contains(term)) { ok = false; break; }
            if (ok) rows.add(new String[] {p, String.valueOf(q.getLong(1))});
          }
        }
      }
      rows.sort((x, y) -> Long.compare(Long.parseLong(y[1]), Long.parseLong(x[1])));
      JSArray a = new JSArray();
      for (String[] row : rows) { if (a.length() >= 500) break; File f = new File(row[0]); if (f.isFile()) a.put(item(f)); }
      done(c, "items", a);
    });
  }

  /** 画像・動画を含むフォルダ一覧（新しい順） */
  @PluginMethod
  public void folders(PluginCall c) {
    Map<String, long[]> m = new HashMap<>();
    for (Uri u : new Uri[] {IMG, VID}) {
      try (Cursor q = getContext().getContentResolver().query(u, new String[] {"_data", "date_modified"}, null, null, null)) {
        while (q != null && q.moveToNext()) {
          String p = q.getString(0);
          String d = p == null ? null : new File(p).getParent();
          if (d == null) continue;
          long[] v = m.get(d);
          if (v == null) m.put(d, v = new long[2]);
          v[0]++;
          v[1] = Math.max(v[1], q.getLong(1));
        }
      }
    }
    List<Map.Entry<String, long[]>> l = new ArrayList<>(m.entrySet());
    l.sort((x, y) -> Long.compare(y.getValue()[1], x.getValue()[1]));
    JSArray a = new JSArray();
    for (Map.Entry<String, long[]> e : l) {
      JSObject o = new JSObject();
      o.put("p", e.getKey());
      o.put("n", e.getValue()[0]);
      o.put("mt", e.getValue()[1] * 1000);
      a.put(o);
    }
    done(c, "items", a);
  }

  /** 移動（同一ストレージはrename、別ストレージはコピー→削除）。同名は連番を付与 */
  @PluginMethod
  public void move(PluginCall c) {
    try {
      File s = new File(c.getString("src")), d = new File(c.getString("dir"));
      d.mkdirs();
      if (c.getBoolean("nomedia", false)) new File(d, ".nomedia").createNewFile();
      String n = c.getString("name", s.getName());
      File t = new File(d, n);
      for (int i = 1; t.exists(); i++) {
        int k = n.lastIndexOf('.');
        t = new File(d, k > 0 ? n.substring(0, k) + " (" + i + ")" + n.substring(k) : n + " (" + i + ")");
      }
      long m = s.lastModified();
      if (!s.renameTo(t)) {
        try (InputStream in = new FileInputStream(s); OutputStream out = new FileOutputStream(t)) {
          byte[] b = new byte[1 << 16];
          int r;
          while ((r = in.read(b)) > 0) out.write(b, 0, r);
        }
        if (!s.delete()) {
          t.delete();
          throw new IOException("元ファイルを削除できません");
        }
      }
      t.setLastModified(m);
      MediaScannerConnection.scanFile(getContext(), new String[] {s.getAbsolutePath(), t.getAbsolutePath()}, null, null);
      JSObject r = new JSObject();
      r.put("p", t.getAbsolutePath());
      c.resolve(r);
    } catch (Exception e) {
      c.reject(String.valueOf(e));
    }
  }

  /** サムネイル生成（キャッシュ）。失敗時は空を返しJS側で原寸を使う */
  @PluginMethod
  public void thumb(PluginCall c) {
    String p = c.getString("p");
    int sz = c.getInt("s", 256);
    boolean sq = Boolean.TRUE.equals(c.getBoolean("sq", false));
    pool.execute(() -> {
      try {
        File f = new File(p);
        File o = new File(getContext().getCacheDir(), "th/" + Integer.toHexString((p + f.lastModified() + f.length() + "|" + sz + (sq ? "q" : "")).hashCode()) + ".jpg");
        if (!o.exists()) {
          o.getParentFile().mkdirs();
          Bitmap b = sq ? decodeSquare(p, sz) : isVid(f.getName()) ? videoThumb(f, sz) : ThumbnailUtils.createImageThumbnail(f, new Size(sz, sz), null);
          if (b == null) throw new Exception("サムネイルを作れませんでした");
          try (FileOutputStream os = new FileOutputStream(o)) {
            b.compress(Bitmap.CompressFormat.JPEG, 80, os);
          }
        }
        JSObject r = new JSObject();
        r.put("p", o.getAbsolutePath());
        c.resolve(r);
      } catch (Exception e) {
        c.resolve(new JSObject());
      }
    });
  }
}
