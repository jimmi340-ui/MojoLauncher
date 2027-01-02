package git.artdeell.mojo;

import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class SkinStudioActivity extends AppCompatActivity {
    private static final int REQ_PICK_SKIN = 701;

    private static final int BG = Color.parseColor("#141013");
    private static final int CARD = Color.parseColor("#1E171B");
    private static final int ORANGE = Color.parseColor("#F97316");
    private static final int CRIMSON = Color.parseColor("#EF4444");
    private static final int GOLD = Color.parseColor("#F59E0B");
    private static final int TEXT = Color.parseColor("#FAF5F3");
    private static final int MUTED = Color.parseColor("#C4B5B0");

    private static final String[] PARTS = {"Hair", "Skin", "Eyes", "Jacket", "Pants", "Shoes"};
    private int[] colors = {
            Color.parseColor("#1F1316"), // Hair
            Color.parseColor("#E0AC69"), // Skin
            Color.parseColor("#F59E0B"), // Eyes
            Color.parseColor("#DC2626"), // Jacket
            Color.parseColor("#27272A"), // Pants
            Color.parseColor("#F97316")  // Shoes
    };

    private static final int[] SWATCHES = {
            Color.parseColor("#EF4444"), Color.parseColor("#F97316"),
            Color.parseColor("#F59E0B"), Color.parseColor("#1F1316"),
            Color.parseColor("#27272A"), Color.parseColor("#E0AC69"),
            Color.parseColor("#8D5524"), Color.parseColor("#22D3EE"),
            Color.parseColor("#22C55E"), Color.parseColor("#FAF5F3")
    };

    private int selectedPart = 3; // Jacket
    private boolean showBack = false;
    private Bitmap skinBitmap;
    private ImageView previewImg;
    private LinearLayout partRow;
    private TextView statusTxt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getSupportActionBar() != null) getSupportActionBar().hide();
        buildUi();
        regenerateSkin();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable roundBox(int fill, int stroke, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private GradientDrawable fireBtn(int radiusDp) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{ORANGE, CRIMSON}
        );
        d.setCornerRadius(dp(radiusDp));
        d.setStroke(dp(1), GOLD);
        return d;
    }

    private void buildUi() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14), dp(14), dp(14), dp(22));
        sv.addView(root);

        // Top Bar
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);

        TextView back = new TextView(this);
        back.setText("←");
        back.setTextColor(TEXT);
        back.setTextSize(22);
        back.setPadding(dp(6), dp(4), dp(14), dp(4));
        back.setOnClickListener(v -> finish());
        bar.addView(back);

        TextView title = new TextView(this);
        title.setText("Skin Studio");
        title.setTextColor(TEXT);
        title.setTextSize(20);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        bar.addView(title, tLp);

        Button flipBtn = new Button(this);
        flipBtn.setText("Front / Back");
        flipBtn.setAllCaps(false);
        flipBtn.setTextSize(12);
        flipBtn.setTextColor(GOLD);
        flipBtn.setBackground(roundBox(CARD, ORANGE, 10));
        flipBtn.setPadding(dp(10), 0, dp(10), 0);
        flipBtn.setOnClickListener(v -> {
            showBack = !showBack;
            renderPreview();
        });
        bar.addView(flipBtn, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(36)));
        root.addView(bar);

        // Preview Card
        LinearLayout pCard = new LinearLayout(this);
        pCard.setOrientation(LinearLayout.VERTICAL);
        pCard.setGravity(Gravity.CENTER);
        pCard.setBackground(roundBox(CARD, Color.parseColor("#47282A"), 16));
        pCard.setPadding(dp(12), dp(14), dp(12), dp(12));
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pLp.topMargin = dp(12);
        root.addView(pCard, pLp);

        previewImg = new ImageView(this);
        previewImg.setScaleType(ImageView.ScaleType.FIT_CENTER);
        pCard.addView(previewImg, new LinearLayout.LayoutParams(dp(200), dp(260)));

        statusTxt = new TextView(this);
        statusTxt.setText("64×64 Minecraft Skin • Ready");
        statusTxt.setTextColor(MUTED);
        statusTxt.setTextSize(11);
        statusTxt.setPadding(0, dp(6), 0, 0);
        pCard.addView(statusTxt);
      // Part Selector Chips
        TextView partLbl = label("Choose Part");
        root.addView(partLbl);

        HorizontalScrollView pScroll = new HorizontalScrollView(this);
        pScroll.setHorizontalScrollBarEnabled(false);
        partRow = new LinearLayout(this);
        partRow.setOrientation(LinearLayout.HORIZONTAL);
        pScroll.addView(partRow);
        root.addView(pScroll);
        refreshPartChips();

        // Color Swatches
        TextView colLbl = label("Pick Color");
        root.addView(colLbl);

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < SWATCHES.length; i++) {
            final int c = SWATCHES[i];
            View sw = new View(this);
            sw.setBackground(roundBox(c, Color.parseColor("#574347"), 10));
            LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(0, dp(38), 1f);
            sLp.setMargins(dp(3), dp(3), dp(3), dp(3));
            sw.setOnClickListener(v -> {
                colors[selectedPart] = c;
                regenerateSkin();
            });
            if (i < 5) row1.addView(sw, sLp); else row2.addView(sw, sLp);
        }
        root.addView(row1);
        root.addView(row2);

        // Quick Presets
        TextView preLbl = label("Quick Presets");
        root.addView(preLbl);

        LinearLayout preRow = new LinearLayout(this);
        preRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] pNames = {"Crimson", "Shadow", "Emerald", "Classic"};
        for (int i = 0; i < pNames.length; i++) {
            final int idx = i;
            Button b = new Button(this);
            b.setText(pNames[i]);
            b.setAllCaps(false);
            b.setTextSize(12);
            b.setTextColor(TEXT);
            b.setBackground(roundBox(CARD, ORANGE, 10));
            LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(0, dp(38), 1f);
            bLp.setMargins(dp(3), 0, dp(3), 0);
            b.setOnClickListener(v -> applyPreset(idx));
            preRow.addView(b, bLp);
        }
        root.addView(preRow);

        // Upload & Download Buttons
        LinearLayout actRow = new LinearLayout(this);
        actRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        aLp.topMargin = dp(16);
        root.addView(actRow, aLp);

        Button upBtn = new Button(this);
        upBtn.setText("Upload Skin PNG");
        upBtn.setAllCaps(false);
        upBtn.setTextColor(TEXT);
        upBtn.setBackground(roundBox(CARD, GOLD, 12));
        LinearLayout.LayoutParams uLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        uLp.setMargins(0, 0, dp(6), 0);
        upBtn.setOnClickListener(v -> pickSkinFromGallery());
        actRow.addView(upBtn, uLp);

        Button dlBtn = new Button(this);
        dlBtn.setText("Download PNG");
        dlBtn.setAllCaps(false);
        dlBtn.setTextColor(Color.WHITE);
        dlBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        dlBtn.setBackground(fireBtn(12));
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        dLp.setMargins(dp(6), 0, 0, 0);
        dlBtn.setOnClickListener(v -> saveSkinPng());
        actRow.addView(dlBtn, dLp);

        setContentView(sv);
    }

    private TextView label(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(GOLD);
        t.setTextSize(12);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setPadding(dp(2), dp(14), 0, dp(6));
        return t;
    }

    private void refreshPartChips() {
        partRow.removeAllViews();
        for (int i = 0; i < PARTS.length; i++) {
            final int idx = i;
            TextView chip = new TextView(this);
            chip.setText(PARTS[i]);
            chip.setTextSize(12);
            chip.setTextColor(idx == selectedPart ? Color.WHITE : MUTED);
            chip.setPadding(dp(14), dp(8), dp(14), dp(8));
            chip.setBackground(idx == selectedPart ? fireBtn(16) : roundBox(CARD, Color.parseColor("#47282A"), 16));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(6), 0);
            chip.setOnClickListener(v -> {
                selectedPart = idx;
                refreshPartChips();
            });
            partRow.addView(chip, lp);
        }
    }

    private void applyPreset(int idx) {
        if (idx == 0) { // Crimson
            colors = new int[]{0xFF1F1316, 0xFFE0AC69, 0xFFF59E0B, 0xFFDC2626, 0xFF27272A, 0xFFF97316};
        } else if (idx == 1) { // Shadow
            colors = new int[]{0xFF111114, 0xFFC68642, 0xFFEF4444, 0xFF1F2937, 0xFF111827, 0xFF4B5563};
        } else if (idx == 2) { // Emerald
            colors = new int[]{0xFF3F2A1D, 0xFFE0AC69, 0xFF22C55E, 0xFF16A34A, 0xFF1F2937, 0xFF374151};
        } else { // Classic
            colors = new int[]{0xFF4A2F1B, 0xFFD9A066, 0xFF3B82F6, 0xFF0EA5E9, 0xFF1D4ED8, 0xFF6B7280};
        }
        regenerateSkin();
    }

    private int shade(int c, float f) {
        int r = Math.min(255, Math.max(0, Math.round(Color.red(c) * f)));
        int g = Math.min(255, Math.max(0, Math.round(Color.green(c) * f)));
        int b = Math.min(255, Math.max(0, Math.round(Color.blue(c) * f)));
        return Color.rgb(r, g, b);
    }

    private void fill(Canvas cv, Paint p, int x, int y, int w, int h, int col) {
        p.setColor(col);
        cv.drawRect(x, y, x + w, y + h, p);
    }

    private void regenerateSkin() {
        skinBitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(skinBitmap);
        Paint p = new Paint();
        p.setAntiAlias(false);

        int hair = colors[0], skin = colors[1], eyes = colors[2];
        int jacket = colors[3], pants = colors[4], shoes = colors[5];
        int skinDark = shade(skin, 0.88f);
        int jacketDark = shade(jacket, 0.82f);

        // Head base & hair
        fill(cv, p, 8, 0, 8, 8, hair);
        fill(cv, p, 16, 0, 8, 8, skinDark);
        fill(cv, p, 0, 8, 32, 8, skin);
        fill(cv, p, 0, 8, 32, 2, hair);
        fill(cv, p, 24, 8, 8, 6, hair);
        fill(cv, p, 0, 8, 4, 4, hair);
        fill(cv, p, 20, 8, 4, 4, hair);
        // Eyes & mouth
        fill(cv, p, 9, 11, 2, 1, Color.WHITE);
        fill(cv, p, 10, 11, 1, 1, eyes);
        fill(cv, p, 13, 11, 2, 1, Color.WHITE);
        fill(cv, p, 13, 11, 1, 1, eyes);
        fill(cv, p, 10, 14, 4, 1, shade(skin, 0.7f));

        // Body (Jacket)
        fill(cv, p, 20, 16, 8, 4, jacketDark);
        fill(cv, p, 28, 16, 8, 4, pants);
        fill(cv, p, 16, 20, 24, 12, jacket);
        fill(cv, p, 23, 20, 2, 12, GOLD); // Crimson/Gold trim

        // Right Arm & Left Arm
        fill(cv, p, 44, 16, 4, 4, jacketDark);
        fill(cv, p, 48, 16, 4, 4, skinDark);
        fill(cv, p, 40, 20, 16, 8, jacket);
        fill(cv, p, 40, 28, 16, 4, skin);
        fill(cv, p, 36, 48, 4, 4, jacketDark);
        fill(cv, p, 40, 48, 4, 4, skinDark);
        fill(cv, p, 32, 52, 16, 8, jacket);
        fill(cv, p, 32, 60, 16, 4, skin);

        // Right Leg & Left Leg (Pants + Shoes)
        fill(cv, p, 4, 16, 4, 4, pants);
        fill(cv, p, 8, 16, 4, 4, shoes);
        fill(cv, p, 0, 20, 16, 10, pants);
        fill(cv, p, 0, 30, 16, 2, shoes);
        fill(cv, p, 20, 48, 4, 4, pants);
        fill(cv, p, 24, 48, 4, 4, shoes);
        fill(cv, p, 16, 52, 16, 10, pants);
        fill(cv, p, 16, 62, 16, 2, shoes);

        statusTxt.setText("64×64 Minecraft Skin • Custom Ready");
        renderPreview();
    }

    private void blit(Canvas dst, Paint p, int sx, int sy, int sw, int sh, int dx, int dy, int dw, int dh) {
        dst.drawBitmap(skinBitmap, new Rect(sx, sy, sx + sw, sy + sh), new Rect(dx, dy, dx + dw, dy + dh), p);
    }

    private void renderPreview() {
        if (skinBitmap == null) return;
        Bitmap out = Bitmap.createBitmap(160, 224, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(out);
        Paint p = new Paint();
        p.setFilterBitmap(false);
        p.setAntiAlias(false);

        int s = 6; // 6px per skin texel
        int cx = 80;
        if (!showBack) {
            blit(cv, p, 8, 8, 8, 8, cx - 4 * s, 12, 8 * s, 8 * s);       // Head front
            blit(cv, p, 20, 20, 8, 12, cx - 4 * s, 12 + 8 * s, 8 * s, 12 * s); // Body
            blit(cv, p, 44, 20, 4, 12, cx - 8 * s, 12 + 8 * s, 4 * s, 12 * s); // R Arm
            blit(cv, p, 36, 52, 4, 12, cx + 4 * s, 12 + 8 * s, 4 * s, 12 * s); // L Arm
            blit(cv, p, 4, 20, 4, 12, cx - 4 * s, 12 + 20 * s, 4 * s, 12 * s); // R Leg
            blit(cv, p, 20, 52, 4, 12, cx, 12 + 20 * s, 4 * s, 12 * s);        // L Leg
        } else {
            blit(cv, p, 24, 8, 8, 8, cx - 4 * s, 12, 8 * s, 8 * s);       // Head back
            blit(cv, p, 32, 20, 8, 12, cx - 4 * s, 12 + 8 * s, 8 * s, 12 * s); // Body back
            blit(cv, p, 44, 52, 4, 12, cx - 8 * s, 12 + 8 * s, 4 * s, 12 * s); // L Arm back
            blit(cv, p, 52, 20, 4, 12, cx + 4 * s, 12 + 8 * s, 4 * s, 12 * s); // R Arm back
            blit(cv, p, 28, 52, 4, 12, cx - 4 * s, 12 + 20 * s, 4 * s, 12 * s); // L Leg back
            blit(cv, p, 12, 20, 4, 12, cx, 12 + 20 * s, 4 * s, 12 * s);         // R Leg back
        }
        previewImg.setImageBitmap(out);
    }

    private void pickSkinFromGallery() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/png");
        startActivityForResult(Intent.createChooser(i, "Select Minecraft Skin PNG"), REQ_PICK_SKIN);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_PICK_SKIN && res == RESULT_OK && data != null && data.getData() != null) {
            try (InputStream is = getContentResolver().openInputStream(data.getData())) {
                Bitmap raw = BitmapFactory.decodeStream(is);
                if (raw != null) {
                    Bitmap norm = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
                    Canvas cv = new Canvas(norm);
                    Paint p = new Paint();
                    p.setFilterBitmap(false);
                    cv.drawBitmap(raw, new Rect(0, 0, raw.getWidth(), raw.getHeight()),
                            new Rect(0, 0, 64, raw.getHeight() <= 32 ? 32 : 64), p);
                    skinBitmap = norm;
                    statusTxt.setText("Uploaded Skin Loaded • Tap Download PNG to Save");
                    renderPreview();
                }
            } catch (Exception e) {
                Toast.makeText(this, "Skin load failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void saveSkinPng() {
        if (skinBitmap == null) return;
        String name = "jodcraft_skin_" + System.currentTimeMillis() + ".png";
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.Images.Media.DISPLAY_NAME, name);
                cv.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                cv.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/JodCraftSkins");
                Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
                if (uri != null) {
                    try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                        skinBitmap.compress(Bitmap.CompressFormat.PNG, 100, os);
                    }
                    Toast.makeText(this, "Saved to Gallery: Pictures/JodCraftSkins/" + name, Toast.LENGTH_LONG).show();
                    statusTxt.setText("Saved to Pictures/JodCraftSkins/" + name);
                    return;
                }
            }
            File dir = new File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "JodCraftSkins");
            if (!dir.exists()) dir.mkdirs();
            File f = new File(dir, name);
            try (FileOutputStream fos = new FileOutputStream(f)) {
                skinBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            }
            Toast.makeText(this, "Saved: " + f.getAbsolutePath(), Toast.LENGTH_LONG).show();
            statusTxt.setText("Saved PNG successfully!");
        } catch (Exception e) {
            Toast.makeText(this, "Save failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
