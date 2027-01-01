package git.artdeell.mojo;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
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

    private final ExecutorService mExecutor = Executors.newFixedThreadPool(2);
    private final Handler mMainHandler = new Handler(Looper.getMainLooper());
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
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        // Top Bar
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
        topBar.addView(backBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));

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

        topBar.addView(titleWrap, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(topBar);

        // Tabs Row
        HorizontalScrollView tabScroll = new HorizontalScrollView(this);
        tabScroll.setHorizontalScrollBarEnabled(false);
        tabScroll.setPadding(dp(12), dp(10), dp(12), dp(4));
        LinearLayout tabRow = new LinearLayout(this);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);

        for (int i = 0; i < TAB_LABELS.length; i++) {
            final int index = i;
            Button tabBtn = new Button(this);
            tabBtn.setText(TAB_LABELS[i]);
            tabBtn.setAllCaps(false);
            tabBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            tabBtn.setTypeface(null, Typeface.BOLD);
            tabBtn.setPadding(dp(14), dp(4), dp(14), dp(4));
            tabBtn.setMinHeight(dp(36));
            tabBtn.setMinimumHeight(dp(36));
            tabBtn.setOnClickListener(v -> {
                mCurrentType = TAB_TYPES[index];
                updateTabStyles();
                performSearch();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
            lp.setMargins(0, 0, dp(8), 0);
            tabRow.addView(tabBtn, lp);
            mTabButtons.add(tabBtn);
        }
        tabScroll.addView(tabRow);
        root.addView(tabScroll);

        // Search Bar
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
        searchRow.addView(searchBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(42)));
        root.addView(searchRow);

        // Status Banner
        mStatusText = new TextView(this);
        mStatusText.setText("Loading popular items...");
        mStatusText.setTextColor(COLOR_TEXT_MUTED);
        mStatusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        mStatusText.setPadding(dp(14), dp(4), dp(14), dp(6));
        root.addView(mStatusText);

        // Results Scroll List
        ScrollView scrollView = new ScrollView(this);
        scrollView.setClipToPadding(false);
        mResultsContainer = new LinearLayout(this);
        mResultsContainer.setOrientation(LinearLayout.VERTICAL);
        mResultsContainer.setPadding(dp(12), dp(4), dp(12), dp(20));
        scrollView.addView(mResultsContainer);
        root.addView(scrollView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        updateTabStyles();
        performSearch();
    }

    private String getActiveFolderLabel() {
        Instance instance = Instances.loadSelectedInstance();
        if (instance == null) {
            return "No instance selected — pick one on home screen";
        }
        File dir = instance.getGameDirectory();
        return "Modrinth  •  Active: " + (dir != null ? dir.getName() : "default");
    }

    private void updateTabStyles() {
        for (int i = 0; i < mTabButtons.size(); i++) {
            Button btn = mTabButtons.get(i);
            boolean active = TAB_TYPES[i].equals(mCurrentType);
            if (active) {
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
                if (!query.isEmpty()) {
                    urlBuilder.append("&query=").append(URLEncoder.encode(query, "UTF-8"));
                }

                String response = httpGet(urlBuilder.toString());
                JSONObject json = new JSONObject(response);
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
                                hit.optLong("downloads", 0)
                        ));
                    }
                }

                postUi(() -> renderResults(items, total, type));
            } catch (Exception e) {
                postUi(() -> mStatusText.setText("Error loading Modrinth: " + e.getMessage()));
            }
        });
    }

    private void renderResults(List<ProjectItem> items, int total, String type) {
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
            card.setPadding(dp(14), dp(12), dp(14), dp(12));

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
            header.addView(title, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView dlBadge = new TextView(this);
            dlBadge.setText(formatDownloads(item.downloads));
            dlBadge.setTextColor(COLOR_CYAN);
            dlBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            dlBadge.setTypeface(null, Typeface.BOLD);
            dlBadge.setPadding(dp(8), 0, 0, 0);
            header.addView(dlBadge);
            card.addView(header);

            TextView author = new TextView(this);
            author.setText("by " + item.author + "  •  " + item.projectType.toUpperCase(Locale.US));
            author.setTextColor(COLOR_EMERALD);
            author.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            author.setPadding(0, dp(2), 0, dp(4));
            card.addView(author);

            if (!item.description.isEmpty()) {
                TextView desc = new TextView(this);
                desc.setText(item.description);
                desc.setTextColor(COLOR_TEXT_MUTED);
                desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                desc.setMaxLines(2);
                desc.setEllipsize(TextUtils.TruncateAt.END);
                card.addView(desc);
            }

            Button installBtn = new Button(this);
            installBtn.setText("Download / Versions");
            installBtn.setAllCaps(false);
            installBtn.setTextColor(COLOR_TEXT);
            installBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            installBtn.setTypeface(null, Typeface.BOLD);
            installBtn.setBackground(makeGradient(COLOR_EMERALD, COLOR_EMERALD_DARK, COLOR_EMERALD_BORDER, 10, 1));
            installBtn.setPadding(dp(12), 0, dp(12), 0);
            installBtn.setOnClickListener(v -> openVersionPicker(item));

            LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(36));
            btnLp.setMargins(0, dp(10), 0, 0);
            card.addView(installBtn, btnLp);

            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cardLp.setMargins(0, 0, 0, dp(10));
            mResultsContainer.addView(card, cardLp);
        }
    }

    private void openVersionPicker(final ProjectItem item) {
        if (mDownloading) {
            Toast.makeText(this, "Download already in progress...", Toast.LENGTH_SHORT).show();
            return;
        }
        mStatusText.setText("Fetching versions for " + item.title + "...");
        mExecutor.execute(() -> {
            try {
                String url = "https://api.modrinth.com/v2/project/" + URLEncoder.encode(item.projectId, "UTF-8") + "/version";
                String response = httpGet(url);
                JSONArray arr = new JSONArray(response);

                List<VersionFile> options = new ArrayList<>();
                int max = Math.min(arr.length(), 25);
                for (int i = 0; i < max; i++) {
                    JSONObject ver = arr.getJSONObject(i);
                    JSONArray files = ver.optJSONArray("files");
                    if (files == null || files.length() == 0) continue;

                    JSONObject picked = files.getJSONObject(0);
                    for (int f = 0; f < files.length(); f++) {
                        JSONObject candidate = files.getJSONObject(f);
                        if (candidate.optBoolean("primary", false)) {
                            picked = candidate;
                            break;
                        }
                    }

                    String dlUrl = picked.optString("url", "");
                    String fileName = picked.optString("filename", "");
                    long size = picked.optLong("size", 0);
                    if (dlUrl.isEmpty() || fileName.isEmpty()) continue;

                    String mcVers = joinArray(ver.optJSONArray("game_versions"), 3);
                    String loaders = joinArray(ver.optJSONArray("loaders"), 2);
                    String verNum = ver.optString("version_number", "?");
                    String label = verNum + "  (" + mcVers + (loaders.isEmpty() ? "" : " • " + loaders) + " • " + formatSize(size) + ")";
                    options.add(new VersionFile(label, dlUrl, fileName));
                }

                postUi(() -> showVersionDialog(item, options));
            } catch (Exception e) {
                postUi(() -> {
                    mStatusText.setText("Failed to load versions: " + e.getMessage());
                    Toast.makeText(this, "Could not load versions", Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void showVersionDialog(final ProjectItem item, final List<VersionFile> options) {
        if (options.isEmpty()) {
            mStatusText.setText("No downloadable files found for " + item.title);
            Toast.makeText(this, "No files found", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[options.size()];
        for (int i = 0; i < options.size(); i++) {
            labels[i] = options.get(i).label;
        }
        new AlertDialog.Builder(this)
                .setTitle(item.title)
                .setItems(labels, (dialog, which) -> startDownload(item, options.get(which)))
                .setNegativeButton("Cancel", null)
                .show();
        mStatusText.setText("Choose a version for " + item.title);
    }

    private void startDownload(final ProjectItem item, final VersionFile file) {
        Instance instance = Instances.loadSelectedInstance();
        if (instance == null || instance.getGameDirectory() == null) {
            Toast.makeText(this, R.string.no_instance, Toast.LENGTH_LONG).show();
            mStatusText.setText("Select a game instance on the home screen first!");
            return;
        }

        final String subFolder;
        if ("shader".equals(item.projectType)) {
            subFolder = "shaderpacks";
        } else if ("resourcepack".equals(item.projectType)) {
            subFolder = "resourcepacks";
        } else if ("modpack".equals(item.projectType)) {
            subFolder = "modpacks";
        } else {
            subFolder = "mods";
        }

        final File targetDir = new File(instance.getGameDirectory(), subFolder);
        FileUtils.ensureDirectorySilently(targetDir);
        if (!targetDir.exists()) targetDir.mkdirs();

        String safeName = file.fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
        final File outFile = new File(targetDir, safeName);

        mDownloading = true;
        mStatusText.setText("Downloading " + safeName + " → " + subFolder + "/ ...");
        Toast.makeText(this, "Downloading " + safeName, Toast.LENGTH_SHORT).show();

        mExecutor.execute(() -> {
            HttpURLConnection conn = null;
            InputStream in = null;
            FileOutputStream out = null;
            try {
                conn = (HttpURLConnection) new URL(file.url).openConnection();
                conn.setInstanceFollowRedirects(true);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(30000);
                conn.setRequestProperty("User-Agent", "JodCraftLauncher/1.0 (Android)");
                conn.connect();

                int code = conn.getResponseCode();
                if (code < 200 || code >= 300) {
                    throw new Exception("HTTP " + code);
                }

                in = conn.getInputStream();
                out = new FileOutputStream(outFile);
                byte[] buffer = new byte[8192];
                int read;
                long totalBytes = 0;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                    totalBytes += read;
                }
                out.flush();

                final long savedBytes = totalBytes;
                postUi(() -> {
                    mDownloading = false;
                    String msg = "Saved " + safeName + " (" + formatSize(savedBytes) + ") in " + subFolder + "/";
                    mStatusText.setText(msg);
                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                });
            } catch (Exception e) {
                postUi(() -> {
                    mDownloading = false;
                    String err = "Download failed: " + e.getMessage();
                    mStatusText.setText(err);
                    Toast.makeText(this, err, Toast.LENGTH_LONG).show();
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
            conn.setRequestProperty("User-Agent", "JodCraftLauncher/1.0 (Android)");
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new Exception("HTTP " + code);
            }
            reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        } finally {
            try { if (reader != null) reader.close(); } catch (Exception ignored) {}
            if (conn != null) conn.disconnect();
        }
    }

    private void postUi(Runnable action) {
        mMainHandler.post(() -> {
            if (!isFinishing() && (Build.VERSION.SDK_INT < 17 || !isDestroyed())) {
                action.run();
            }
        });
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null && mSearchInput != null) {
            imm.hideSoftInputFromWindow(mSearchInput.getWindowToken(), 0);
        }
    }

    private GradientDrawable makeRounded(int fillColor, int strokeColor, int radiusDp, int strokeDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fillColor);
        d.setCornerRadius(dp(radiusDp));
        d.setStroke(dp(strokeDp), strokeColor);
        return d;
    }

    private GradientDrawable makeGradient(int topColor, int botColor, int strokeColor, int radiusDp, int strokeDp) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM, new int[]{topColor, botColor});
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(dp(radiusDp));
        d.setStroke(dp(strokeDp), strokeColor);
        return d;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private String formatDownloads(long count) {
        if (count >= 1_000_000) return String.format(Locale.US, "%.1fM DL", count / 1_000_000.0);
        if (count >= 1_000) return String.format(Locale.US, "%.1fK DL", count / 1_000.0);
        return count + " DL";
    }

    private String formatSize(long bytes) {
        if (bytes >= 1024 * 1024) return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
        if (bytes >= 1024) return String.format(Locale.US, "%d KB", bytes / 1024);
        return bytes + " B";
    }

    private String joinArray(@Nullable JSONArray arr, int maxItems) {
        if (arr == null || arr.length() == 0) return "";
        StringBuilder sb = new StringBuilder();
        int limit = Math.min(arr.length(), maxItems);
        for (int i = 0; i < limit; i++) {
            if (i > 0) sb.append(", ");
            sb.append(arr.optString(i));
        }
        if (arr.length() > maxItems) sb.append("...");
        return sb.toString();
    }

    @Override
    protected void onDestroy() {
        mExecutor.shutdownNow();
        super.onDestroy();
    }

    private static class ProjectItem {
        final String projectId;
        final String title;
        final String author;
        final String description;
        final String projectType;
        final long downloads;

        ProjectItem(String projectId, String title, String author, String description, String projectType, long downloads) {
            this.projectId = projectId;
            this.title = title;
            this.author = author;
            this.description = description;
            this.projectType = projectType;
            this.downloads = downloads;
        }
    }

    private static class VersionFile {
        final String label;
        final String url;
        final String fileName;

        VersionFile(String label, String url, String fileName) {
            this.label = label;
            this.url = url;
            this.fileName = fileName;
        }
    }
}
