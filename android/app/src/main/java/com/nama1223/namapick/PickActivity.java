package com.nama1223.namapick;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.util.LruCache;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class PickActivity extends Activity {
    private final List<File> files = new ArrayList<>();
    private final Set<Integer> selected = new LinkedHashSet<>();
    private Button okBtn;
    private boolean allowMultiple = false;
    private final LruCache<String, Bitmap> thumbs = new LruCache<>(64);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        allowMultiple = getIntent().getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false);
        loadImages();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText(allowMultiple ? "NamaPick（複数選択できます）" : "NamaPick");
        title.setTextSize(18);
        title.setPadding(24, 36, 24, 20);
        title.setBackgroundColor(0xFF2E7D5B);
        title.setTextColor(0xFFFFFFFF);
        root.addView(title);

        GridView grid = new GridView(this);
        grid.setNumColumns(3);
        grid.setVerticalSpacing(6);
        grid.setHorizontalSpacing(6);
        grid.setPadding(6, 6, 6, 6);
        grid.setAdapter(new BaseAdapter() {
            public int getCount() { return files.size(); }
            public Object getItem(int i) { return files.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View convert, ViewGroup parent) {
                ImageView iv = convert instanceof ImageView ? (ImageView) convert : new ImageView(PickActivity.this);
                int size = parent.getWidth() / 3;
                iv.setLayoutParams(new GridView.LayoutParams(size, size));
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setPadding(selected.contains(i) ? 10 : 0, selected.contains(i) ? 10 : 0,
                              selected.contains(i) ? 10 : 0, selected.contains(i) ? 10 : 0);
                iv.setBackgroundColor(selected.contains(i) ? 0xFF2E7D5B : 0x00000000);
                String path = files.get(i).getAbsolutePath();
                Bitmap b = thumbs.get(path);
                if (b == null) {
                    BitmapFactory.Options o = new BitmapFactory.Options();
                    o.inJustDecodeBounds = true;
                    BitmapFactory.decodeFile(path, o);
                    int sample = 1;
                    while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= 360) sample *= 2;
                    o.inJustDecodeBounds = false;
                    o.inSampleSize = sample;
                    b = BitmapFactory.decodeFile(path, o);
                    if (b != null) thumbs.put(path, b);
                }
                iv.setImageBitmap(b);
                return iv;
            }
        });
        grid.setOnItemClickListener((parent, view, pos, id) -> {
            if (!allowMultiple) {
                finishWith(java.util.Collections.singletonList(files.get(pos)));
                return;
            }
            if (selected.contains(pos)) selected.remove(pos); else selected.add(pos);
            okBtn.setText("選択を送信（" + selected.size() + "枚）");
            okBtn.setEnabled(!selected.isEmpty());
            ((BaseAdapter) grid.getAdapter()).notifyDataSetChanged();
        });
        root.addView(grid, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        if (allowMultiple) {
            okBtn = new Button(this);
            okBtn.setText("選択を送信（0枚）");
            okBtn.setEnabled(false);
            okBtn.setTextSize(18);
            okBtn.setPadding(24, 36, 24, 36);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(16, 12, 16, 72);
            okBtn.setLayoutParams(lp);
            okBtn.setOnClickListener(v -> {
                List<File> chosen = new ArrayList<>();
                for (int i : selected) chosen.add(files.get(i));
                finishWith(chosen);
            });
            root.addView(okBtn);
        }
        setContentView(root);
    }

    private void loadImages() {
        String[] proj = { MediaStore.Images.Media.DATA };
        try (Cursor c = getContentResolver().query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI, proj, null, null,
                MediaStore.Images.Media.DATE_MODIFIED + " DESC")) {
            if (c == null) return;
            int idx = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATA);
            while (c.moveToNext() && files.size() < 600) {
                String path = c.getString(idx);
                if (path != null) {
                    File f = new File(path);
                    if (f.exists()) files.add(f);
                }
            }
        } catch (Exception ignored) {}
    }

    private void finishWith(List<File> chosen) {
        Intent result = new Intent();
        ArrayList<Uri> uris = new ArrayList<>();
        for (File f : chosen) {
            Uri uri = androidx.core.content.FileProvider.getUriForFile(
                this, getPackageName() + ".fileprovider", f);
            uris.add(uri);
            grantUriPermission(getCallingPackage(), uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        }
        if (uris.size() == 1) {
            result.setData(uris.get(0));
        } else {
            ClipData clip = new ClipData("NamaPick", new String[]{"image/*"},
                new ClipData.Item(uris.get(0)));
            for (int i = 1; i < uris.size(); i++) clip.addItem(new ClipData.Item(uris.get(i)));
            result.setClipData(clip);
            result.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
        }
        result.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        setResult(RESULT_OK, result);
        finish();
    }
}
