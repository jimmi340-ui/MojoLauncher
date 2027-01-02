package git.artdeell.mojo.fragments;

import static git.artdeell.mojo.Tools.openPath;
import static git.artdeell.mojo.Tools.shareLog;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.kdt.mcgui.ProgressLayout;
import com.kdt.mcgui.mcVersionSpinner;

import git.artdeell.mojo.CustomControlsActivity;
import git.artdeell.mojo.ModrinthBrowserActivity;
import git.artdeell.mojo.R;
import git.artdeell.mojo.SkinStudioActivity;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.contracts.OpenDocumentWithExtension;
import git.artdeell.mojo.extra.ExtraConstants;
import git.artdeell.mojo.extra.ExtraCore;
import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.Instances;
import git.artdeell.mojo.utils.FileUtils;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class MainMenuFragment extends Fragment {
    public static final String TAG = "MainMenuFragment";
    private static final String CURRENT_VERSION = "v2.0.0";
    private static final String LATEST_API = "https://api.github.com/repos/jimmi340-ui/JodCraftLauncher/releases/latest";
    private static boolean sUpdateChecked = false;

    private mcVersionSpinner mVersionSpinner;
    private final ActivityResultLauncher<Object> mModInstallerLauncher =
            registerForActivityResult(new OpenDocumentWithExtension("jar"), (data) -> {
                if (data != null) Tools.launchModInstaller(requireContext(), data);
            });

    public MainMenuFragment() {
        super(R.layout.fragment_launcher);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Button mNewsButton = view.findViewById(R.id.news_button);
        Button mDiscordButton = view.findViewById(R.id.social_media_button);
        Button mModsShadersButton = view.findViewById(R.id.mods_shaders_button);
        Button mSkinStudioButton = view.findViewById(R.id.skin_studio_button);
        Button mCustomControlButton = view.findViewById(R.id.custom_control_button);
        Button mInstallJarButton = view.findViewById(R.id.install_jar_button);
        Button mShareLogsButton = view.findViewById(R.id.share_logs_button);
        Button mOpenDirectoryButton = view.findViewById(R.id.open_files_button);
        ImageButton mEditProfileButton = view.findViewById(R.id.edit_profile_button);
        Button mPlayButton = view.findViewById(R.id.play_button);
        mVersionSpinner = view.findViewById(R.id.mc_version_spinner);

        mNewsButton.setOnClickListener(v -> Tools.openURL(requireActivity(), Tools.URL_HOME));
        mDiscordButton.setOnClickListener(v -> Tools.openURL(requireActivity(), getString(R.string.social_media_invite)));
        if (mModsShadersButton != null) {
            mModsShadersButton.setOnClickListener(v -> startActivity(new Intent(requireContext(), ModrinthBrowserActivity.class)));
        }
        if (mSkinStudioButton != null) {
            mSkinStudioButton.setOnClickListener(v -> startActivity(new Intent(requireContext(), SkinStudioActivity.class)));
        }
        mCustomControlButton.setOnClickListener(v -> startActivity(new Intent(requireContext(), CustomControlsActivity.class)));
        mInstallJarButton.setOnClickListener(v -> runInstallerWithConfirmation());
        mEditProfileButton.setOnClickListener(v -> mVersionSpinner.openProfileEditor(requireActivity()));
        mPlayButton.setOnClickListener(v -> ExtraCore.setValue(ExtraConstants.LAUNCH_GAME, true));
        mShareLogsButton.setOnClickListener((v) -> shareLog(requireContext()));
        mOpenDirectoryButton.setOnClickListener((v) -> openGameDirectory(v.getContext()));
        mNewsButton.setOnLongClickListener((v) -> {
            Tools.swapFragment(requireActivity(), GamepadMapperFragment.class, GamepadMapperFragment.TAG, null);
            return true;
        });

        checkForUpdateOnce();
    }

    private void checkForUpdateOnce() {
        if (sUpdateChecked) return;
        sUpdateChecked = true;
        new Thread(() -> {
            HttpURLConnection conn = null;
            BufferedReader reader = null;
            try {
                conn = (HttpURLConnection) new URL(LATEST_API).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setRequestProperty("User-Agent", "JodCraftLauncher/2.0 (Android)");
                if (conn.getResponseCode() < 200 || conn.getResponseCode() >= 300) return;
                reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                JSONObject json = new JSONObject(sb.toString());
                String latestTag = json.optString("tag_name", "").trim();
                if (!isNewerVersion(latestTag, CURRENT_VERSION)) return;
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (!isAdded() || getActivity() == null || getActivity().isFinishing()) return;
                    new AlertDialog.Builder(requireContext())
                            .setTitle("New Update: " + latestTag)
                            .setMessage("A newer version of JodCraftLauncher is available. Download it from the official website?")
                            .setPositiveButton("Update Now", (d, w) -> {
                                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(ModrinthBrowserActivity.SITE_URL));
                                startActivity(i);
                            })
                            .setNegativeButton("Later", null)
                            .show();
                });
            } catch (Exception ignored) {
            } finally {
                try { if (reader != null) reader.close(); } catch (Exception ignored) {}
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private boolean isNewerVersion(String latest, String current) {
        if (latest == null || latest.isEmpty()) return false;
        String[] a = latest.replaceFirst("^[vV]", "").split("\\.");
        String[] b = current.replaceFirst("^[vV]", "").split("\\.");
        int len = Math.max(a.length, b.length);
        for (int i = 0; i < len; i++) {
            int av = 0, bv = 0;
            try { if (i < a.length) av = Integer.parseInt(a[i].replaceAll("[^0-9].*", "")); } catch (Exception ignored) {}
            try { if (i < b.length) bv = Integer.parseInt(b[i].replaceAll("[^0-9].*", "")); } catch (Exception ignored) {}
            if (av != bv) return av > bv;
        }
        return false;
    }

    private void openGameDirectory(Context context) {
        Instance instance = Instances.loadSelectedInstance();
        if (instance == null) {
            Toast.makeText(context, R.string.no_instance, Toast.LENGTH_LONG).show();
            return;
        }
        File gameDirectory = instance.getGameDirectory();
        if (FileUtils.ensureDirectorySilently(gameDirectory)) {
            openPath(context, gameDirectory, false);
        } else {
            Toast.makeText(context, R.string.gamedir_open_failed, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        ExtraCore.setValue(ExtraConstants.REFRESH_ACCOUNT_SPINNER, true);
    }

    private void runInstallerWithConfirmation() {
        if (!ProgressLayout.ensureNoOngoingTasks(requireContext())) return;
        mModInstallerLauncher.launch(null);
    }
}
