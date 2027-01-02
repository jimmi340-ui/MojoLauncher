package git.artdeell.mojo;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.LruCache;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.Instances;
import git.artdeell.mojo.utils.FileUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ModrinthBrowserActivity extends AppCompatActivity {
    public static final String SITE_URL = "https://jimmi340-ui.github.io/JodCraftLauncher/";

    // Theme C — Nether Crimson Palette
    private static final int COLOR_BG = Color.parseColor("#141013");
    private static final int COLOR_BAR = Color.parseColor("#0E0A0C");
    private static final int COLOR_CARD_TOP = Color.parseColor("#24191E");
    private static final int COLOR_CARD_BOT = Color.parseColor("#171115");
    private static final int COLOR_EMERALD = Color.parseColor("#F97316");
    private static final int COLOR_EMERALD_DARK = Color.parseColor("#EF4444");
    private static final int COLOR_EMERALD_BORDER = Color.parseColor("#F59E0B");
    private static final int COLOR_BORDER_SOFT = Color.parseColor("#66F97316");
    private static final int COLOR_TAB_IDLE = Color.parseColor("#23191D");
    private static final int COLOR_TEXT = Color.parseColor("#FAF5F3");
    private static final int COLOR_TEXT_MUTED = Color.parseColor("#C4B5B0");
    private static final int COLOR_CYAN = Color.parseColor("#F59E0B");
    private static final int COLOR_DANGER = Color.parseColor("#EF4444");
    private static final int COLOR_DANGER_BG = Color.parseColor("#3A1F24");

    private static final String[] TAB_LABELS = {"Mods", "Shaders", "Packs", "Modpacks", "Installed"};
    private static final String[] TAB_TYPES = {"mod", "shader", "resourcepack", "modpack", "installed"};
    private static final String[] FOLDERS = {"mods", "shaderpacks", "resourcepacks", "modpacks"};

    private final ExecutorService mExecutor = Executors.newFixedThreadPool(4);
    private final Handler mMainHandler = new Handler(Looper.getMainLooper());
    private final LruCache<String, Bitmap> mIconCache = new LruCache<>(64);
    private final List<Button> mTabButtons = new ArrayList<>();

    private String mCurrentType = "mod";
    private EditText mSearchInput;
    private LinearLayout mSearchRow;
    private HorizontalScrollView mQuickScroll;
    private LinearLayout mQuickRow;
    private TextView mStatusText;
    private LinearLayout mResultsContainer;
    private boolean mDownloading = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(COLOR_BAR);
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(COLOR_BG);
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(COLOR_BAR);
        topBar.setPadding(dp(12), dp(10), dp(12), dp(10));

        Button backBtn = makeTopBtn("Back", COLOR_BORDER_SOFT, v -> finish());
        topBar.addView(backBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));

        LinearLayout titleWrap = new LinearLayout(this);
        titleWrap.setOrientation(LinearLayout.VERTICAL);
        titleWrap.setPadding(dp(10), 0, dp(8), 0);
        TextView title = new TextView(this);
        title.setText("Mods & Shaders");
        title.setTextColor(COLOR_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(null, Typeface.BOLD);
        titleWrap.addView(title);
        TextView subtitle = new TextView(this);
        subtitle.setText(getActiveFolderLabel());
        subtitle.setTextColor(COLOR_EMERALD);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        subtitle.setSingleLine(true);
        subtitle.setEllipsize(TextUtils.TruncateAt.END);
        titleWrap.addView(subtitle);
        topBar.addView(titleWrap, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button shareBtn = makeTopBtn("Share", COLOR_CYAN, v -> shareApp());
        topBar.addView(shareBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));
        root.addView(topBar);

        HorizontalScrollView tabScroll = new HorizontalScrollView(this);
        tabScroll.setHorizontalScrollBarEnabled(false);
        tabScroll.setPadding(dp(12), dp(10), dp(12), dp(4));
        LinearLayout tabRow = new LinearLayout(this);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < TAB_LABELS.length; i++) {
            final int idx = i;
            Button tabBtn = new Button(this);
            tabBtn.setText(TAB_LABELS[i]);
            tabBtn.setAllCaps(false);
            tabBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            tabBtn.setTypeface(null, Typeface.BOLD);
            tabBtn.setPadding(dp(13), dp(4), dp(13), dp(4));
            tabBtn.setMinHeight(dp(36));
            tabBtn.setMinimumHeight(dp(36));
            tabBtn.setOnClickListener(v -> {
                mCurrentType = TAB_TYPES[idx];
                updateTabStyles();
                rebuildQuickChips();
                refreshContent();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
            lp.setMargins(0, 0, dp(8), 0);
            tabRow.addView(tabBtn, lp);
            mTabButtons.add(tabBtn);
        }
        tabScroll.addView(tabRow);
        root.addView(tabScroll);

        mQuickScroll = new HorizontalScrollView(this);
        mQuickScroll.setHorizontalScrollBarEnabled(false);
        mQuickScroll.setPadding(dp(12), dp(2), dp(12), dp(2));
        mQuickRow = new LinearLayout(this);
        mQuickRow.setOrientation(LinearLayout.HORIZONTAL);
        mQuickScroll.addView(mQuickRow);
        root.addView(mQuickScroll);

        mSearchRow = new LinearLayout(this);
        mSearchRow.setOrientation(LinearLayout.HORIZONTAL);
        mSearchRow.setGravity(Gravity.CENTER_VERTICAL);
        mSearchRow.setPadding(dp(12), dp(6), dp(12), dp(4));
        mSearchInput = new EditText(this);
        mSearchInput.setHint("Search sodium, fps, iris, shaders...");
        mSearchInput.setHintTextColor(COLOR_TEXT_MUTED);
        mSearchInput.setTextColor(COLOR_TEXT);
        mSearchInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        mSearchInput.setSingleLine(true);
        mSearchInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        mSearchInput.setPadding(dp(14), dp(8), dp(14), dp(8));
        mSearchInput.setBackground(makeRounded(COLOR_TAB_IDLE, COLOR_BORDER_SOFT, 12, 1));
        mSearchInput.setOnEditorActionListener((v, id, ev) -> {
            if (id == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard();
                performSearch();
                return true;
            }
            return false;
        });
        LinearLayout.LayoutParams inputLp = new LinearLayout.LayoutParams(0, dp(42), 1f);
        inputLp.setMargins(0, 0, dp(8), 0);
        mSearchRow.addView(mSearchInput, inputLp);

        Button searchBtn = new Button(this);
        searchBtn.setText("Search");
        searchBtn.setAllCaps(false);
        searchBtn.setTextColor(COLOR_TEXT);
        searchBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        searchBtn.setTypeface(null, Typeface.BOLD);
        searchBtn.setPadding(dp(16), 0, dp(16), 0);
        searchBtn.setBackground(makeGradient(COLOR_EMERALD, COLOR_EMERALD_DARK, COLOR_EMERALD_BORDER, 12, 1));
        searchBtn.setOnClickListener(v -> {
            hideKeyboard();
            performSearch();
        });
        mSearchRow.addView(searchBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(42)));
        root.addView(mSearchRow);

        mStatusText = new TextView(this);
        mStatusText.setText("Loading popular items...");
        mStatusText.setTextColor(COLOR_TEXT_MUTED);
        mStatusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        mStatusText.setPadding(dp(14), dp(4), dp(14), dp(6));
        root.addView(mStatusText);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setClipToPadding(false);
        mResultsContainer = new LinearLayout(this);
        mResultsContainer.setOrientation(LinearLayout.VERTICAL);
        mResultsContainer.setPadding(dp(12), dp(4), dp(12), dp(20));
        scrollView.addView(mResultsContainer);
        root.addView(scrollView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        updateTabStyles();
        rebuildQuickChips();
        refreshContent();
    }
  private Button makeTopBtn(String text, int stroke, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(COLOR_TEXT);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        b.setTypeface(null, Typeface.BOLD);
        b.setBackground(makeRounded(COLOR_TAB_IDLE, stroke, 10, 1));
        b.setPadding(dp(12), dp(4), dp(12), dp(4));
        b.setMinHeight(dp(36));
        b.setMinimumHeight(dp(36));
        b.setOnClickListener(l);
        return b;
    }

    private void shareApp() {
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("text/plain");
        share.putExtra(Intent.EXTRA_SUBJECT, "JodCraftLauncher");
        share.putExtra(Intent.EXTRA_TEXT,
                "Download JodCraftLauncher v2.0 — Real Minecraft: Java Edition for Android (Nether Crimson UI, Skin Studio & FPS Mods): " + SITE_URL);
        startActivity(Intent.createChooser(share, "Share JodCraftLauncher"));
    }

    private String getActiveFolderLabel() {
        Instance instance = Instances.loadSelectedInstance();
        if (instance == null) return "No instance selected";
        File dir = instance.getGameDirectory();
        return "Modrinth  •  Active: " + (dir != null ? dir.getName() : "default");
    }

    private void updateTabStyles() {
        for (int i = 0; i < mTabButtons.size(); i++) {
            Button btn = mTabButtons.get(i);
            if (TAB_TYPES[i].equals(mCurrentType)) {
                btn.setBackground(makeGradient(COLOR_EMERALD, COLOR_EMERALD_DARK, COLOR_EMERALD_BORDER, 18, 1));
                btn.setTextColor(COLOR_TEXT);
            } else {
                btn.setBackground(makeRounded(COLOR_TAB_IDLE, COLOR_BORDER_SOFT, 18, 1));
                btn.setTextColor(COLOR_TEXT_MUTED);
            }
        }
    }

    private void rebuildQuickChips() {
        mQuickRow.removeAllViews();
        boolean isInstalled = "installed".equals(mCurrentType);
        mQuickScroll.setVisibility(isInstalled ? View.GONE : View.VISIBLE);
        mSearchRow.setVisibility(isInstalled ? View.GONE : View.VISIBLE);
        if (isInstalled) return;
        String[] chips;
        if ("shader".equals(mCurrentType)) {
            chips = new String[]{"MakeUp", "Sildur", "BSL", "Complementary"};
        } else if ("resourcepack".equals(mCurrentType)) {
            chips = new String[]{"Fresh Animations", "Faithful", "Fullbright", "Bare Bones"};
        } else if ("modpack".equals(mCurrentType)) {
            chips = new String[]{"Fabulously Optimized", "Simply Optimized", "Sodium Plus", "Adrenaline"};
        } else {
            chips = new String[]{"Sodium", "Lithium", "FerriteCore", "Entity Culling", "ImmediatelyFast", "ModernFix", "MoreCulling", "Krypton", "BadOptimizations", "Iris", "Fabric API"};
        }
        for (final String q : chips) {
            Button c = new Button(this);
            c.setText(q);
            c.setAllCaps(false);
            c.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            c.setTextColor(COLOR_CYAN);
            c.setBackground(makeRounded(COLOR_BG, COLOR_CYAN, 14, 1));
            c.setPadding(dp(11), dp(2), dp(11), dp(2));
            c.setMinHeight(dp(28));
            c.setMinimumHeight(dp(28));
            c.setOnClickListener(v -> {
                mSearchInput.setText(q);
                performSearch();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(28));
            lp.setMargins(0, 0, dp(6), 0);
            mQuickRow.addView(c, lp);
        }
    }

    private void refreshContent() {
        if ("installed".equals(mCurrentType)) renderInstalled();
        else performSearch();
    }

    private void renderInstalled() {
        mResultsContainer.removeAllViews();
        Instance instance = Instances.loadSelectedInstance();
        if (instance == null || instance.getGameDirectory() == null) {
            mStatusText.setText("Select a game instance on the home screen first.");
            return;
        }
        File base = instance.getGameDirectory();
        int totalCount = 0;
        for (final String folder : FOLDERS) {
            File dir = new File(base, folder);
            File[] files = dir.isDirectory() ? dir.listFiles() : null;
            if (files == null || files.length == 0) continue;
            Arrays.sort(files, new Comparator<File>() {
                @Override public int compare(File a, File b) { return a.getName().compareToIgnoreCase(b.getName()); }
            });
            for (final File f : files) {
                if (!f.isFile()) continue;
                totalCount++;
                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setBackground(makeGradient(COLOR_CARD_TOP, COLOR_CARD_BOT, COLOR_BORDER_SOFT, 14, 1));
                card.setPadding(dp(12), dp(10), dp(12), dp(10));
                LinearLayout info = new LinearLayout(this);
                info.setOrientation(LinearLayout.VERTICAL);
                TextView name = new TextView(this);
                name.setText(f.getName());
                name.setTextColor(COLOR_TEXT);
                name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                name.setTypeface(null, Typeface.BOLD);
                name.setSingleLine(true);
                name.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                info.addView(name);
                TextView meta = new TextView(this);
                meta.setText(folder + "/  •  " + formatSize(f.length()));
                meta.setTextColor(COLOR_EMERALD);
                meta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
                info.addView(meta);
                card.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                Button del = new Button(this);
                del.setText("Delete");
                del.setAllCaps(false);
                del.setTextColor(Color.parseColor("#FCA5A5"));
                del.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
                del.setTypeface(null, Typeface.BOLD);
                del.setBackground(makeRounded(COLOR_DANGER_BG, COLOR_DANGER, 10, 1));
                del.setPadding(dp(10), dp(2), dp(10), dp(2));
                del.setOnClickListener(v -> new AlertDialog.Builder(this)
                        .setTitle("Delete file?")
                        .setMessage("Remove " + f.getName() + " from " + folder + "/?")
                        .setPositiveButton("Delete", (d, w) -> {
                            boolean ok = f.delete();
                            Toast.makeText(this, ok ? "Deleted " + f.getName() : "Could not delete", Toast.LENGTH_SHORT).show();
                            renderInstalled();
                        })
                        .setNegativeButton("Cancel", null).show());
                LinearLayout.LayoutParams delLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34));
                delLp.setMargins(dp(8), 0, 0, 0);
                card.addView(del, delLp);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, 0, 0, dp(8));
                mResultsContainer.addView(card, lp);
            }
        }
        mStatusText.setText(totalCount == 0 ? "No mods, shaders or packs installed yet." : "Installed files: " + totalCount + "  •  Tap Delete to remove");
    }

    private void performSearch() {
        final String query = mSearchInput.getText().toString().trim();
        final String type = mCurrentType;
        mStatusText.setText("Searching Modrinth " + type + "s...");
        mResultsContainer.removeAllViews();
        mExecutor.execute(() -> {
            try {
                String facets = "[[\"project_type:" + type + "\"]]";
                StringBuilder sb = new StringBuilder("https://api.modrinth.com/v2/search?limit=20&index=downloads&facets=")
                        .append(URLEncoder.encode(facets, "UTF-8"));
                if (!query.isEmpty()) sb.append("&query=").append(URLEncoder.encode(query, "UTF-8"));
                JSONObject json = new JSONObject(httpGet(sb.toString()));
                JSONArray hits = json.optJSONArray("hits");
                int total = json.optInt("total_hits", 0);
                List<ProjectItem> items = new ArrayList<>();
                if (hits != null) {
                    for (int i = 0; i < hits.length(); i++) {
                        JSONObject h = hits.getJSONObject(i);
                        items.add(new ProjectItem(
                                h.optString("project_id"),
                                h.optString("title", "Untitled"),
                                h.optString("author", "Unknown"),
                                h.optString("description", ""),
                                h.optString("project_type", type),
                                h.optString("icon_url", ""),
                                h.optLong("downloads", 0)));
                    }
                }
                postUi(() -> renderResults(items, total, type));
            } catch (Exception e) {
                postUi(() -> mStatusText.setText("Error loading Modrinth: " + e.getMessage()));
            }
        });
    }private void renderResults(List<ProjectItem> items, int total, String type) {
        mResultsContainer.removeAllViews();
        if (items.isEmpty()) {
            mStatusText.setText("No " + type + "s found. Try another keyword.");
            return;
        }
        mStatusText.setText("Showing " + items.size() + " of " + total + " " + type + "s  •  Tap Download to pick version");
        for (final ProjectItem item : items) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(makeGradient(COLOR_CARD_TOP, COLOR_CARD_BOT, COLOR_BORDER_SOFT, 14, 1));
            card.setPadding(dp(12), dp(12), dp(12), dp(12));

            LinearLayout topRow = new LinearLayout(this);
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(Gravity.TOP);

            FrameLayout iconBox = new FrameLayout(this);
            iconBox.setBackground(makeRounded(COLOR_BG, COLOR_BORDER_SOFT, 10, 1));
            final int rpx = dp(10);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                iconBox.setOutlineProvider(new ViewOutlineProvider() {
                    @Override public void getOutline(View v, Outline o) {
                        o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), rpx);
                    }
                });
                iconBox.setClipToOutline(true);
            }
            TextView fb = new TextView(this);
            fb.setText(item.title.isEmpty() ? "?" : item.title.substring(0, 1).toUpperCase(Locale.US));
            fb.setTextColor(COLOR_EMERALD);
            fb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
            fb.setTypeface(null, Typeface.BOLD);
            fb.setGravity(Gravity.CENTER);
            iconBox.addView(fb, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iconBox.addView(iv, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            if (!item.iconUrl.isEmpty()) loadIconAsync(item.iconUrl, iv);

            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(50), dp(50));
            ilp.setMargins(0, 0, dp(10), 0);
            topRow.addView(iconBox, ilp);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);

            LinearLayout hdr = new LinearLayout(this);
            hdr.setGravity(Gravity.CENTER_VERTICAL);
            TextView t = new TextView(this);
            t.setText(item.title);
            t.setTextColor(COLOR_TEXT);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            t.setTypeface(null, Typeface.BOLD);
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            hdr.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView dl = new TextView(this);
            dl.setText(formatDownloads(item.downloads));
            dl.setTextColor(COLOR_CYAN);
            dl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            dl.setTypeface(null, Typeface.BOLD);
            dl.setPadding(dp(8), 0, 0, 0);
            hdr.addView(dl);
            col.addView(hdr);

            TextView auth = new TextView(this);
            auth.setText("by " + item.author + "  •  " + item.projectType.toUpperCase(Locale.US));
            auth.setTextColor(COLOR_EMERALD);
            auth.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            auth.setSingleLine(true);
            auth.setEllipsize(TextUtils.TruncateAt.END);
            auth.setPadding(0, dp(1), 0, dp(3));
            col.addView(auth);

            if (!item.description.isEmpty()) {
                TextView desc = new TextView(this);
                desc.setText(item.description);
                desc.setTextColor(COLOR_TEXT_MUTED);
                desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                desc.setMaxLines(2);
                desc.setEllipsize(TextUtils.TruncateAt.END);
                col.addView(desc);
            }
            topRow.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(topRow);

            Button btn = new Button(this);
            btn.setText("Download / Versions");
            btn.setAllCaps(false);
            btn.setTextColor(COLOR_TEXT);
            btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            btn.setTypeface(null, Typeface.BOLD);
            btn.setBackground(makeGradient(COLOR_EMERALD, COLOR_EMERALD_DARK, COLOR_EMERALD_BORDER, 10, 1));
            btn.setOnClickListener(v -> openVersionPicker(item));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(36));
            blp.setMargins(0, dp(10), 0, 0);
            card.addView(btn, blp);

            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.setMargins(0, 0, 0, dp(10));
            mResultsContainer.addView(card, clp);
        }
    }

    private void loadIconAsync(final String urlStr, final ImageView target) {
        target.setTag(urlStr);
        Bitmap cached = mIconCache.get(urlStr);
        if (cached != null) { target.setImageBitmap(cached); return; }
        mExecutor.execute(() -> {
            HttpURLConnection conn = null;
            InputStream in = null;
            try {
                conn = (HttpURLConnection) new URL(urlStr).openConnection();
                conn.setInstanceFollowRedirects(true);
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(12000);
                conn.setRequestProperty("User-Agent", "JodCraftLauncher/2.0 (Android)");
                if (conn.getResponseCode() < 200 || conn.getResponseCode() >= 300) return;
                in = conn.getInputStream();
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) != -1) baos.write(buf, 0, n);
                byte[] bytes = baos.toByteArray();
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(bytes, 0, bytes.length, o);
                int s = 1;
                while (o.outWidth / s > 256 || o.outHeight / s > 256) s *= 2;
                o.inJustDecodeBounds = false;
                o.inSampleSize = s;
                final Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, o);
                if (bmp == null) return;
                mIconCache.put(urlStr, bmp);
                postUi(() -> { if (urlStr.equals(target.getTag())) target.setImageBitmap(bmp); });
            } catch (Exception ignored) {
            } finally {
                try { if (in != null) in.close(); } catch (Exception ignored) {}
                if (conn != null) conn.disconnect();
            }
        });
    }

    private void openVersionPicker(final ProjectItem item) {
        if (mDownloading) {
            Toast.makeText(this, "Download already in progress...", Toast.LENGTH_SHORT).show();
            return;
        }
        mStatusText.setText("Fetching versions for " + item.title + "...");
        mExecutor.execute(() -> {
            try {
                JSONArray arr = new JSONArray(httpGet(
                        "https://api.modrinth.com/v2/project/" + URLEncoder.encode(item.projectId, "UTF-8") + "/version"));
                List<VersionFile> opts = new ArrayList<>();
                for (int i = 0; i < Math.min(arr.length(), 25); i++) {
                    JSONObject ver = arr.getJSONObject(i);
                    JSONArray files = ver.optJSONArray("files");
                    if (files == null || files.length() == 0) continue;
                    JSONObject p = files.getJSONObject(0);
                    for (int f = 0; f < files.length(); f++) {
                        JSONObject c = files.getJSONObject(f);
                        if (c.optBoolean("primary", false)) { p = c; break; }
                    }
                    String dl = p.optString("url", ""), fn = p.optString("filename", "");
                    if (dl.isEmpty() || fn.isEmpty()) continue;
                    String mc = joinArray(ver.optJSONArray("game_versions"), 3);
                    String ld = joinArray(ver.optJSONArray("loaders"), 2);
                    opts.add(new VersionFile(
                            ver.optString("version_number", "?") + " (" + mc + (ld.isEmpty() ? "" : " • " + ld) + " • " + formatSize(p.optLong("size", 0)) + ")",
                            dl, fn));
                }
                postUi(() -> {
                    if (opts.isEmpty()) {
                        Toast.makeText(this, "No files found", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String[] lbl = new String[opts.size()];
                    for (int i = 0; i < opts.size(); i++) lbl[i] = opts.get(i).label;
                    new AlertDialog.Builder(this)
                            .setTitle(item.title)
                            .setItems(lbl, (d, w) -> startDownload(item, opts.get(w)))
                            .setNegativeButton("Cancel", null).show();
                    mStatusText.setText("Choose a version for " + item.title);
                });
            } catch (Exception e) {
                postUi(() -> {
                    mStatusText.setText("Failed: " + e.getMessage());
                    Toast.makeText(this, "Could not load versions", Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void startDownload(final ProjectItem item, final VersionFile file) {
        Instance instance = Instances.loadSelectedInstance();
        if (instance == null || instance.getGameDirectory() == null) {
            Toast.makeText(this, R.string.no_instance, Toast.LENGTH_LONG).show();
            return;
        }
        final String sub = "shader".equals(item.projectType) ? "shaderpacks"
                : "resourcepack".equals(item.projectType) ? "resourcepacks"
                : "modpack".equals(item.projectType) ? "modpacks" : "mods";
        final File dir = new File(instance.getGameDirectory(), sub);
        FileUtils.ensureDirectorySilently(dir);
        if (!dir.exists()) dir.mkdirs();
        String safe = file.fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
        final File outF = new File(dir, safe);
        mDownloading = true;
        mStatusText.setText("Downloading " + safe + " → " + sub + "/ ...");
        mExecutor.execute(() -> {
            HttpURLConnection conn = null;
            InputStream in = null;
            FileOutputStream out = null;
            try {
                conn = (HttpURLConnection) new URL(file.url).openConnection();
                conn.setInstanceFollowRedirects(true);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(30000);
                conn.setRequestProperty("User-Agent", "JodCraftLauncher/2.0 (Android)");
                if (conn.getResponseCode() < 200 || conn.getResponseCode() >= 300) {
                    throw new Exception("HTTP " + conn.getResponseCode());
                }
                in = conn.getInputStream();
                out = new FileOutputStream(outF);
                byte[] b = new byte[8192];
                int r;
                long t = 0;
                while ((r = in.read(b)) != -1) { out.write(b, 0, r); t += r; }
                out.flush();
                final long saved = t;
                postUi(() -> {
                    mDownloading = false;
                    String m = "Saved " + safe + " (" + formatSize(saved) + ") in " + sub + "/";
                    mStatusText.setText(m);
                    Toast.makeText(this, m, Toast.LENGTH_LONG).show();
                });
            } catch (Exception e) {
                postUi(() -> {
                    mDownloading = false;
                    String m = "Download failed: " + e.getMessage();
                    mStatusText.setText(m);
                    Toast.makeText(this, m, Toast.LENGTH_LONG).show();
                });
            } finally {
                try { if (out != null) out.close(); } catch (Exception ignored) {}
                try { if (in != null) in.close(); } catch (Exception ignored) {}
                if (conn != null) conn.disconnect();
            }
        });
    }

    private String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = null;
        BufferedReader reader = null;
        try {
            conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setInstanceFollowRedirects(true);
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(20000);
            conn.setRequestProperty("User-Agent", "JodCraftLauncher/2.0 (Android)");
            if (conn.getResponseCode() < 200 || conn.getResponseCode() >= 300) {
                throw new Exception("HTTP " + conn.getResponseCode());
            }
            reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            return sb.toString();
        } finally {
            try { if (reader != null) reader.close(); } catch (Exception ignored) {}
            if (conn != null) conn.disconnect();
        }
    }

    private void postUi(Runnable a) {
        mMainHandler.post(() -> {
            if (!isFinishing() && (Build.VERSION.SDK_INT < 17 || !isDestroyed())) a.run();
        });
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null && mSearchInput != null) {
            imm.hideSoftInputFromWindow(mSearchInput.getWindowToken(), 0);
        }
    }

    private GradientDrawable makeRounded(int f, int s, int r, int sw) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(f);
        d.setCornerRadius(dp(r));
        d.setStroke(dp(sw), s);
        return d;
    }

    private GradientDrawable makeGradient(int t, int b, int s, int r, int sw) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{t, b});
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(dp(r));
        d.setStroke(dp(sw), s);
        return d;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private String formatDownloads(long c) {
        if (c >= 1_000_000) return String.format(Locale.US, "%.1fM DL", c / 1_000_000.0);
        if (c >= 1_000) return String.format(Locale.US, "%.1fK DL", c / 1_000.0);
        return c + " DL";
    }

    private String formatSize(long b) {
        if (b >= 1024 * 1024) return String.format(Locale.US, "%.1f MB", b / (1024.0 * 1024.0));
        if (b >= 1024) return String.format(Locale.US, "%d KB", b / 1024);
        return b + " B";
    }

    private String joinArray(@Nullable JSONArray arr, int max) {
        if (arr == null || arr.length() == 0) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(arr.length(), max); i++) {
            if (i > 0) sb.append(", ");
            sb.append(arr.optString(i));
        }
        if (arr.length() > max) sb.append("...");
        return sb.toString();
    }

    @Override
    protected void onDestroy() {
        mExecutor.shutdownNow();
        super.onDestroy();
    }

    private static class ProjectItem {
        final String projectId, title, author, description, projectType, iconUrl;
        final long downloads;
        ProjectItem(String p, String t, String a, String d, String pt, String ic, long dl) {
            projectId = p; title = t; author = a; description = d;
            projectType = pt; iconUrl = ic; downloads = dl;
        }
    }

    private static class VersionFile {
        final String label, url, fileName;
        VersionFile(String l, String u, String f) {
            label = l; url = u; fileName = f;
        }
    }
}
