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
import android.widget.FrameLayout;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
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

        // 本体（app.html 既定テーマ「みどり」）に寄せた配色
        final int BG = 0xFF15181D, SF = 0xFF1E232A, TX = 0xFFE9ECEF, AC = 0xFF6CC4A1;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        TextView title = new TextView(this);
        title.setText(allowMultiple ? "NamaPick（複数選択できます）" : "NamaPick");
        title.setTextSize(18);
        title.setPadding(24, 36, 24, 20);
        title.setBackgroundColor(SF);
        title.setTextColor(TX);
        root.addView(title);

        GridView grid = new GridView(this);
        grid.setNumColumns(4);
        grid.setVerticalSpacing(4);
        grid.setHorizontalSpacing(4);
        grid.setPadding(4, 4, 4, 4);
        grid.setBackgroundColor(BG);
        grid.setAdapter(new BaseAdapter() {
            public int getCount() { return files.size(); }
            public Object getItem(int i) { return files.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View convert, ViewGroup parent) {
                FrameLayout cell = convert instanceof FrameLayout ? (FrameLayout) convert : null;
                ImageView iv;
                TextView badge;
                if (cell == null) {
                    cell = new FrameLayout(PickActivity.this);
                    iv = new ImageView(PickActivity.this);
                    iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    cell.addView(iv, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                    badge = new TextView(PickActivity.this);
                    badge.setGravity(Gravity.CENTER);
                    badge.setTextSize(15);
                    FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(56, 56);
                    blp.gravity = Gravity.TOP | Gravity.END;
                    blp.setMargins(0, 8, 8, 0);
                    cell.addView(badge, blp);
                    cell.setTag(new View[]{iv, badge});
                } else {
                    View[] v = (View[]) cell.getTag();
                    iv = (ImageView) v[0];
                    badge = (TextView) v[1];
                }
                int size = parent.getWidth() / 4;
                cell.setLayoutParams(new GridView.LayoutParams(size, size));
                boolean on = selected.contains(i);
                iv.setPadding(on ? 6 : 0, on ? 6 : 0, on ? 6 : 0, on ? 6 : 0);
                iv.setBackgroundColor(on ? AC : 0x00000000);
                // 本体の選択モードと同じ、右上の丸印（未選択は空丸、選択中は✓）
                badge.setVisibility(allowMultiple ? View.VISIBLE : View.GONE);
                badge.setText(on ? "✓" : "");
                badge.setTextColor(0xFF08261C);
                GradientDrawable gd = new GradientDrawable();
                gd.setShape(GradientDrawable.OVAL);
                gd.setColor(on ? AC : 0x66000000);
                gd.setStroke(4, on ? AC : 0xFFFFFFFF);
                badge.setBackground(gd);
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
                return cell;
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
            GradientDrawable bgd = new GradientDrawable();
            bgd.setCornerRadius(28);
            bgd.setColor(selected.isEmpty() ? SF : AC);
            okBtn.setBackground(bgd);
            okBtn.setTextColor(selected.isEmpty() ? 0xFF8D96A1 : 0xFF08261C);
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
            GradientDrawable bgd0 = new GradientDrawable();
            bgd0.setCornerRadius(28);
            bgd0.setColor(SF);
            okBtn.setBackground(bgd0);
            okBtn.setTextColor(0xFF8D96A1);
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
