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
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.app.AlertDialog;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TreeMap;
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
    private final List<File> allFiles = new ArrayList<>();
    private String folderFilter = "";
    private int dateMode = 0; // 0=年月日 1=年月 2=年
    private GridView grid;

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
        root.setPadding(0, 110, 0, 130);
        TextView title = new TextView(this);
        title.setText(allowMultiple ? "NamaPick（複数選択できます）" : "NamaPick");
        title.setTextSize(18);
        title.setPadding(24, 36, 24, 20);
        title.setBackgroundColor(SF);
        title.setTextColor(TX);
        root.addView(title);
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setBackgroundColor(SF);
        controls.setPadding(16, 8, 16, 16);
        Spinner folderSpinner = new Spinner(this);
        java.util.TreeMap<String,Integer> folderCounts = new java.util.TreeMap<>();
        for (File f : allFiles) {
            String parent = f.getParentFile() != null ? f.getParentFile().getName() : "";
            folderCounts.put(parent, folderCounts.containsKey(parent) ? folderCounts.get(parent)+1 : 1);
        }
        final List<String> folderNames = new ArrayList<>();
        folderNames.add("すべてのフォルダ");
        for (java.util.Map.Entry<String,Integer> e : folderCounts.entrySet())
            folderNames.add(e.getKey() + " (" + e.getValue() + ")");
        ArrayAdapter<String> fAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, folderNames);
        fAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        folderSpinner.setAdapter(fAdapter);
        folderSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int pos, long id) {
                folderFilter = pos == 0 ? "" : folderNames.get(pos).replaceAll(" \\(\\d+\\)$", "");
                applyFilter();
            }
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });
        controls.addView(folderSpinner, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button dateBtn = new Button(this);
        dateBtn.setText("年月日");
        dateBtn.setOnClickListener(v -> {
            dateMode = (dateMode + 1) % 3;
            dateBtn.setText(dateMode == 0 ? "年月日" : dateMode == 1 ? "年月" : "年");
            ((BaseAdapter) grid.getAdapter()).notifyDataSetChanged();
        });
        controls.addView(dateBtn);
        root.addView(controls);

        grid = new GridView(this);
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
                    TextView dateLabel = new TextView(PickActivity.this);
                    dateLabel.setTextSize(10);
                    dateLabel.setTextColor(0xFFFFFFFF);
                    dateLabel.setBackgroundColor(0x66000000);
                    dateLabel.setPadding(6, 2, 6, 2);
                    FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    dlp.gravity = Gravity.BOTTOM | Gravity.START;
                    cell.addView(dateLabel, dlp);
                    cell.setTag(new View[]{iv, badge, dateLabel});
                } else {
                    View[] v = (View[]) cell.getTag();
                    iv = (ImageView) v[0];
                    badge = (TextView) v[1];
                    TextView dl = (TextView) v[2];
                    String fmt = dateMode == 0 ? "yyyy/MM/dd" : dateMode == 1 ? "yyyy/MM" : "yyyy";
                    dl.setText(new SimpleDateFormat(fmt, Locale.JAPAN).format(new Date(files.get(i).lastModified())));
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
        final float[] lastTouch = new float[2];
        grid.setOnTouchListener((v, ev) -> {
            if (ev.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                lastTouch[0] = ev.getX(); lastTouch[1] = ev.getY();
            }
            return false;
        });
        grid.setOnItemClickListener((parent, view, pos, id) -> {
            if (allowMultiple) {
                int[] loc = new int[2];
                view.getLocationOnScreen(loc);
                int[] gloc = new int[2];
                grid.getLocationOnScreen(gloc);
                float relX = lastTouch[0] - (loc[0] - gloc[0]);
                float relY = lastTouch[1] - (loc[1] - gloc[1]);
                boolean nearCircle = relX > view.getWidth() * 0.55f && relY < view.getHeight() * 0.45f;
                if (!nearCircle) { showPreview(pos); return; }
            }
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
            while (c.moveToNext() && files.size() < 2000) {
                String path = c.getString(idx);
                if (path != null) {
                    File f = new File(path);
                    if (f.exists()) { files.add(f); allFiles.add(f); }
                }
            }
        } catch (Exception ignored) {}
    }

    private void applyFilter() {
        files.clear();
        selected.clear();
        for (File f : allFiles) {
            if (folderFilter.isEmpty() || (f.getParentFile() != null && folderFilter.equals(f.getParentFile().getName())))
                files.add(f);
        }
        if (okBtn != null) { okBtn.setText("選択を送信（0枚）"); okBtn.setEnabled(false); }
        if (grid != null && grid.getAdapter() != null) ((BaseAdapter) grid.getAdapter()).notifyDataSetChanged();
    }

    private void showPreview(int pos) {
        File f = files.get(pos);
        ImageView iv = new ImageView(this);
        iv.setAdjustViewBounds(true);
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inSampleSize = 2;
        iv.setImageBitmap(BitmapFactory.decodeFile(f.getAbsolutePath(), o));
        boolean on = selected.contains(pos);
        new AlertDialog.Builder(this)
            .setTitle(f.getName())
            .setView(iv)
            .setPositiveButton(on ? "選択を解除" : "選択する", (d, w) -> {
                if (selected.contains(pos)) selected.remove(pos); else selected.add(pos);
                if (okBtn != null) {
                    okBtn.setText("選択を送信（" + selected.size() + "枚）");
                    okBtn.setEnabled(!selected.isEmpty());
                }
                ((BaseAdapter) grid.getAdapter()).notifyDataSetChanged();
            })
            .setNegativeButton("閉じる", null)
            .show();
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
