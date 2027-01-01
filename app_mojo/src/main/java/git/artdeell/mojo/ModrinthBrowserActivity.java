package git.artdeell.mojo;

import android.app.AlertDialog;
import android.content.Context;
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
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ModrinthBrowserActivity extends AppCompatActivity {
  private static final int COLOR_BG = Color.parseColor("#1E242B");
  private static final int COLOR_BAR = Color.parseColor("#262E38");
  private static final int COLOR_CARD_TOP = Color.parseColor("#28323E");
  private static final int COLOR_CARD_BOT = Color.parseColor("#1D242D");
  private static final int COLOR_EMERALD = Color.parseColor("#22C55E");
  private static final int COLOR_EMERALD_DARK = Color.parseColor("#16A34A");
  private static final int COLOR_EMERALD_BORDER = Color.parseColor("#86EFAC");
  private static final int COLOR_BORDER_SOFT = Color.parseColor("#5522C55E");
  private static final int COLOR_TAB_IDLE = Color.parseColor("#2B3440");
  private static final int COLOR_TEXT = Color.parseColor("#F8FAFC");
  private static final int COLOR_TEXT_MUTED = Color.parseColor("#CBD5E1");
  private static final int COLOR_CYAN = Color.parseColor("#38BDF8");
  private static final String[] TAB_LABELS = {"Mods", "Shaders", "Packs", "Modpacks"};
  private static final String[] TAB_TYPES = {"mod", "shader", "resourcepack", "modpack"};
  private final ExecutorService mExecutor = Executors.newFixedThreadPool(4);
  private final Handler mMainHandler = new Handler(Looper.getMainLooper());
  private final LruCache<String, Bitmap> mIconCache = new LruCache<>(64);
  private final List<Button> mTabButtons = new ArrayList<>();
  private String mCurrentType = "mod";
  private EditText mSearchInput;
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

    Button backBtn = new Button(this);
    backBtn.setText("Back");
    backBtn.setAllCaps(false);
    backBtn.setTextColor(COLOR_TEXT);
    backBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
    backBtn.setBackground(makeRounded(COLOR_TAB_IDLE, COLOR_BORDER_SOFT, 10, 1));
    backBtn.setPadding(dp(12), dp(4), dp(12), dp(4));
    backBtn.setMinHeight(dp(36));
    backBtn.setMinimumHeight(dp(36));
    backBtn.setOnClickListener(v -> finish());
    topBar.addView(backBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));

    LinearLayout titleWrap = new LinearLayout(this);
    titleWrap.setOrientation(LinearLayout.VERTICAL);
    titleWrap.setPadding(dp(12), 0, 0, 0);
    TextView title = new TextView(this);
    title.setText("Mods & Shaders");
    title.setTextColor(COLOR_TEXT);
    title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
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
      tabBtn.setPadding(dp(14), dp(4), dp(14), dp(4));
      tabBtn.setMinHeight(dp(36));
      tabBtn.setMinimumHeight(dp(36));
      tabBtn.setOnClickListener(v -> {
        mCurrentType = TAB_TYPES[idx];
        updateTabStyles();
        performSearch();
      });
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
      lp.setMargins(0, 0, dp(8), 0);
      tabRow.addView(tabBtn, lp);
      mTabButtons.add(tabBtn);
    }
    tabScroll.addView(tabRow);
    root.addView(tabScroll);

    LinearLayout searchRow = new LinearLayout(this);
    searchRow.setOrientation(LinearLayout.HORIZONTAL);
    searchRow.setGravity(Gravity.CENTER_VERTICAL);
    searchRow.setPadding(dp(12), dp(6), dp(12), dp(6));
    mSearchInput = new EditText(this);
    mSearchInput.setHint("Search sodium, iris, shaders...");
    mSearchInput.setHintTextColor(COLOR_TEXT_MUTED);
    mSearchInput.setTextColor(COLOR_TEXT);
    mSearchInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
    mSearchInput.setSingleLine(true);
    mSearchInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
    mSearchInput.setPadding(dp(14), dp(8), dp(14), dp(8));
    mSearchInput.setBackground(makeRounded(COLOR_TAB_IDLE, COLOR_BORDER_SOFT, 12, 1));
    mSearchInput.setOnEditorActionListener((v, actionId, event) -> {
      if (actionId == EditorInfo.IME_ACTION_SEARCH) {
        hideKeyboard();
        performSearch();
        return true;
      }
      return false;
    });
    LinearLayout.LayoutParams inputLp = new LinearLayout.LayoutParams(0, dp(42), 1f);
    inputLp.setMargins(0, 0, dp(8), 0);
    searchRow.addView(mSearchInput, inputLp);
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
    searchRow.addView(searchBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(42)));
    root.addView(searchRow);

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
    performSearch();
  }

  private String getActiveFolderLabel() {
    Instance instance = Instances.loadSelectedInstance();
    if (instance == null) return "No instance selected — pick one on home screen";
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

  private void performSearch() {
    final String query = mSearchInput.getText().toString().trim();
    final String type = mCurrentType;
    mStatusText.setText("Searching Modrinth " + type + "s...");
    mResultsContainer.removeAllViews();
    mExecutor.execute(() -> {
      try {
        String facets = "[[\"project_type:" + type + "\"]]";
        StringBuilder urlBuilder = new StringBuilder("https://api.modrinth.com/v2/search?limit=20&index=downloads&facets=");
        urlBuilder.append(URLEncoder.encode(facets, "UTF-8"));
        if (!query.isEmpty()) urlBuilder.append("&query=").append(URLEncoder.encode(query, "UTF-8"));
        JSONObject json = new JSONObject(httpGet(urlBuilder.toString()));
        JSONArray hits = json.optJSONArray("hits");
        int total = json.optInt("total_hits", 0);
        List<ProjectItem> items = new ArrayList<>();
        if (hits != null) {
          for (int i = 0; i < hits.length(); i++) {
            JSONObject hit = hits.getJSONObject(i);
            items.add(new ProjectItem(
                hit.optString("project_id"),
                hit.optString("title", "Untitled"),
                hit.optString("author", "Unknown"),
                hit.optString("description", ""),
                hit.optString("project_type", type),
                hit.optString("icon_url", ""),
                hit.optLong("downloads", 0)));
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
      final int radiusPx = dp(10);
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
        iconBox.setOutlineProvider(new ViewOutlineProvider() {
          @Override
          public void getOutline(View view, Outline outline) {
            outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radiusPx);
          }
        });
        iconBox.setClipToOutline(true);
      }
      TextView fallback = new TextView(this);
      fallback.setText(item.title.isEmpty() ? "?" : item.title.substring(0, 1).toUpperCase(Locale.US));
      fallback.setTextColor(COLOR_EMERALD);
      fallback.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
      fallback.setTypeface(null, Typeface.BOLD);
      fallback.setGravity(Gravity.CENTER);
      iconBox.addView(fallback, new FrameLayout.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

      ImageView iconView = new ImageView(this);
      iconView.setScaleType(ImageView.ScaleType.CENTER_CROP);
      iconBox.addView(iconView, new FrameLayout.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      if (!item.iconUrl.isEmpty()) loadIconAsync(item.iconUrl, iconView);

      LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(50), dp(50));
      iconLp.setMargins(0, 0, dp(10), 0);
      topRow.addView(iconBox, iconLp);

      LinearLayout infoCol = new LinearLayout(this);
      infoCol.setOrientation(LinearLayout.VERTICAL);
      LinearLayout header = new LinearLayout(this);
      header.setOrientation(LinearLayout.HORIZONTAL);
      header.setGravity(Gravity.CENTER_VERTICAL);
      TextView title = new TextView(this);
      title.setText(item.title);
      title.setTextColor(COLOR_TEXT);
      title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
      title.setTypeface(null, Typeface.BOLD);
      title.setSingleLine(true);
      title.setEllipsize(TextUtils.TruncateAt.END);
      header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
      TextView dlBadge = new TextView(this);
      dlBadge.setText(formatDownloads(item.downloads));
      dlBadge.setTextColor(COLOR_CYAN);
      dlBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
      dlBadge.setTypeface(null, Typeface.BOLD);
      dlBadge.setPadding(dp(8), 0, 0, 0);
      header.addView(dlBadge);
      infoCol.addView(header);

      TextView author = new TextView(this);
      author.setText("by " + item.author + "  •  " + item.projectType.toUpperCase(Locale.US));
      author.setTextColor(COLOR_EMERALD);
      author.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
      author.setSingleLine(true);
      author.setEllipsize(TextUtils.TruncateAt.END);
      author.setPadding(0, dp(1), 0, dp(3));
      infoCol.addView(author);

      if (!item.description.isEmpty()) {
        TextView desc = new TextView(this);
        desc.setText(item.description);
        desc.setTextColor(COLOR_TEXT_MUTED);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        desc.setMaxLines(2);
        desc.setEllipsize(TextUtils.TruncateAt.END);
        infoCol.addView(desc);
      }
      topRow.addView(infoCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
      card.addView(topRow);

      Button installBtn = new Button(this);
      installBtn.setText("Download / Versions");
      installBtn.setAllCaps(false);
      installBtn.setTextColor(COLOR_TEXT);
      installBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
      installBtn.setTypeface(null, Typeface.BOLD);
      installBtn.setBackground(makeGradient(COLOR_EMERALD, COLOR_EMERALD_DARK, COLOR_EMERALD_BORDER, 10, 1));
      installBtn.setOnClickListener(v -> openVersionPicker(item));
      LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(36));
      btnLp.setMargins(0, dp(10), 0, 0);
      card.addView(installBtn, btnLp);

      LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      cardLp.setMargins(0, 0, 0, dp(10));
      mResultsContainer.addView(card, cardLp);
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
        conn.setRequestProperty("User-Agent", "JodCraftLauncher/1.0 (Android)");
        if (conn.getResponseCode() < 200 || conn.getResponseCode() >= 300) return;
        in = conn.getInputStream();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) != -1) baos.write(buf, 0, n);
        byte[] bytes = baos.toByteArray();
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);
        int sample = 1;
        while (opts.outWidth / sample > 256 || opts.outHeight / sample > 256) sample *= 2;
        opts.inJustDecodeBounds = false;
        opts.inSampleSize = sample;
        final Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);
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
    if (mDownloading) { Toast.makeText(this, "Download already in progress...", Toast.LENGTH_SHORT).show(); return; }
    mStatusText.setText("Fetching versions for " + item.title + "...");
    mExecutor.execute(() -> {
      try {
        String url = "https://api.modrinth.com/v2/project/" + URLEncoder.encode(item.projectId, "UTF-8") + "/version";
        JSONArray arr = new JSONArray(httpGet(url));
        List<VersionFile> options = new ArrayList<>();
        for (int i = 0; i < Math.min(arr.length(), 25); i++) {
          JSONObject ver = arr.getJSONObject(i);
          JSONArray files = ver.optJSONArray("files");
          if (files == null || files.length() == 0) continue;
          JSONObject picked = files.getJSONObject(0);
          for (int f = 0; f < files.length(); f++) {
            JSONObject c = files.getJSONObject(f);
            if (c.optBoolean("primary", false)) { picked = c; break; }
          }
          String dlUrl = picked.optString("url", ""), fn = picked.optString("filename", "");
          if (dlUrl.isEmpty() || fn.isEmpty()) continue;
          String mc = joinArray(ver.optJSONArray("game_versions"), 3), ld = joinArray(ver.optJSONArray("loaders"), 2);
          options.add(new VersionFile(ver.optString("version_number", "?") + "  (" + mc + (ld.isEmpty() ? "" : " • " + ld) + " • " + formatSize(picked.optLong("size", 0)) + ")", dlUrl, fn));
        }
        postUi(() -> showVersionDialog(item, options));
      } catch (Exception e) {
        postUi(() -> { mStatusText.setText("Failed: " + e.getMessage()); Toast.makeText(this, "Could not load versions", Toast.LENGTH_SHORT).show(); });
      }
    });
  }

  private void showVersionDialog(final ProjectItem item, final List<VersionFile> options) {
    if (options.isEmpty()) { Toast.makeText(this, "No files found", Toast.LENGTH_SHORT).show(); return; }
    String[] labels = new String[options.size()];
    for (int i = 0; i < options.size(); i++) labels[i] = options.get(i).label;
    new AlertDialog.Builder(this).setTitle(item.title)
        .setItems(labels, (d, which) -> startDownload(item, options.get(which)))
        .setNegativeButton("Cancel", null).show();
    mStatusText.setText("Choose a version for " + item.title);
  }

  private void startDownload(final ProjectItem item, final VersionFile file) {
    Instance instance = Instances.loadSelectedInstance();
    if (instance == null || instance.getGameDirectory() == null) { Toast.makeText(this, R.string.no_instance, Toast.LENGTH_LONG).show(); return; }
    final String sub = "shader".equals(item.projectType) ? "shaderpacks" : "resourcepack".equals(item.projectType) ? "resourcepacks" : "modpack".equals(item.projectType) ? "modpacks" : "mods";
    final File dir = new File(instance.getGameDirectory(), sub);
    FileUtils.ensureDirectorySilently(dir);
    if (!dir.exists()) dir.mkdirs();
    String safeName = file.fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
    final File outFile = new File(dir, safeName);
    mDownloading = true;
    mStatusText.setText("Downloading " + safeName + " → " + sub + "/ ...");
    mExecutor.execute(() -> {
      HttpURLConnection conn = null; InputStream in = null; FileOutputStream out = null;
      try {
        conn = (HttpURLConnection) new URL(file.url).openConnection();
        conn.setInstanceFollowRedirects(true); conn.setConnectTimeout(15000); conn.setReadTimeout(30000);
        conn.setRequestProperty("User-Agent", "JodCraftLauncher/1.0 (Android)");
        if (conn.getResponseCode() < 200 || conn.getResponseCode() >= 300) throw new Exception("HTTP " + conn.getResponseCode());
        in = conn.getInputStream(); out = new FileOutputStream(outFile);
        byte[] b = new byte[8192]; int r; long t = 0;
        while ((r = in.read(b)) != -1) { out.write(b, 0, r); t += r; }
        out.flush(); final long saved = t;
        postUi(() -> { mDownloading = false; String m = "Saved " + safeName + " (" + formatSize(saved) + ") in " + sub + "/"; mStatusText.setText(m); Toast.makeText(this, m, Toast.LENGTH_LONG).show(); });
      } catch (Exception e) {
        postUi(() -> { mDownloading = false; String m = "Download failed: " + e.getMessage(); mStatusText.setText(m); Toast.makeText(this, m, Toast.LENGTH_LONG).show(); });
      } finally {
        try { if (out != null) out.close(); } catch (Exception ignored) {}
        try { if (in != null) in.close(); } catch (Exception ignored) {}
        if (conn != null) conn.disconnect();
      }
    });
  }

  private String httpGet(String urlStr) throws Exception {
    HttpURLConnection conn = null; BufferedReader reader = null;
    try {
      conn = (HttpURLConnection) new URL(urlStr).openConnection();
      conn.setInstanceFollowRedirects(true); conn.setConnectTimeout(15000); conn.setReadTimeout(20000);
      conn.setRequestProperty("User-Agent", "JodCraftLauncher/1.0 (Android)");
      if (conn.getResponseCode() < 200 || conn.getResponseCode() >= 300) throw new Exception("HTTP " + conn.getResponseCode());
      reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
      StringBuilder sb = new StringBuilder(); String line;
      while ((line = reader.readLine()) != null) sb.append(line);
      return sb.toString();
    } finally {
      try { if (reader != null) reader.close(); } catch (Exception ignored) {}
      if (conn != null) conn.disconnect();
    }
  }

  private void postUi(Runnable action) {
    mMainHandler.post(() -> { if (!isFinishing() && (Build.VERSION.SDK_INT < 17 || !isDestroyed())) action.run(); });
  }
  private void hideKeyboard() {
    InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
    if (imm != null && mSearchInput != null) imm.hideSoftInputFromWindow(mSearchInput.getWindowToken(), 0);
  }
  private GradientDrawable makeRounded(int fill, int stroke, int rad, int sw) {
    GradientDrawable d = new GradientDrawable(); d.setShape(GradientDrawable.RECTANGLE); d.setColor(fill); d.setCornerRadius(dp(rad)); d.setStroke(dp(sw), stroke); return d;
  }
  private GradientDrawable makeGradient(int top, int bot, int stroke, int rad, int sw) {
    GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bot}); d.setShape(GradientDrawable.RECTANGLE); d.setCornerRadius(dp(rad)); d.setStroke(dp(sw), stroke); return d;
  }
  private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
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
    for (int i = 0; i < Math.min(arr.length(), max); i++) { if (i > 0) sb.append(", "); sb.append(arr.optString(i)); }
    if (arr.length() > max) sb.append("...");
    return sb.toString();
  }
  @Override protected void onDestroy() { mExecutor.shutdownNow(); super.onDestroy(); }
  private static class ProjectItem {
    final String projectId, title, author, description, projectType, iconUrl; final long downloads;
    ProjectItem(String p, String t, String a, String d, String pt, String ic, long dl) {
      projectId = p; title = t; author = a; description = d; projectType = pt; iconUrl = ic; downloads = dl;
    }
  }
  private static class VersionFile {
    final String label, url, fileName;
    VersionFile(String l, String u, String f) { label = l; url = u; fileName = f; }
  }
}
