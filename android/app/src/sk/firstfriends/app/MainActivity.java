package sk.firstfriends.app;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.view.Window;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    /** Where the latest app content lives (GitHub Pages). Empty = updates off. */
    static final String UPDATE_URL = "https://lukasmrvan-dotcom.github.io/myska-nelka/index.html";
    /** Native shell version; content declares the minimum it needs via ff2-min-native. */
    static final int NATIVE_VERSION = 4;
    private static final int MAX_BYTES = 3 * 1024 * 1024;
    private long lastCheck = 0;
    private volatile boolean justUpdated = false;

    private WebView web;
    private TextToSpeech tts;
    private volatile boolean ttsReady = false;
    private volatile boolean ttsLangOk = false;
    private String curAcc = null;

    /** Sets accent (GB/US) and rate; falls back to the other English variant if missing. */
    private synchronized void applyVoice(String acc, float rate) {
        if (!acc.equals(curAcc)) {
            Locale want = "US".equals(acc) ? Locale.US : Locale.UK;
            Locale other = "US".equals(acc) ? Locale.UK : Locale.US;
            int r = tts.setLanguage(want);
            boolean ok = !(r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED);
            if (!ok) {
                r = tts.setLanguage(other);
                ok = !(r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED);
            }
            ttsLangOk = ok;
            curAcc = acc;
        }
        tts.setSpeechRate(rate);
    }
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("ff2", Context.MODE_PRIVATE);

        boolean dark = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        int bg = dark ? Color.rgb(0x1f, 0x17, 0x10) : Color.rgb(0xff, 0xf8, 0xee);
        Window w = getWindow();
        w.setStatusBarColor(bg);
        w.setNavigationBarColor(bg);
        if (!dark) {
            int flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (android.os.Build.VERSION.SDK_INT >= 26) flags |= 0x10; // SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            w.getDecorView().setSystemUiVisibility(flags);
        }

        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override public void onInit(int status) {
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true;
                    applyVoice("GB", 0.8f);
                }
            }
        });

        web = new WebView(this);
        web.setBackgroundColor(bg);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setTextZoom(100);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient());
        web.addJavascriptInterface(new Bridge(), "AndroidApp");
        setContentView(web);
        loadContent();
        checkForUpdate();
    }

    // ---------- content + updates ----------
    private File cacheFile() { return new File(getFilesDir(), "index.html"); }

    private static int meta(String html, String name) {
        if (html == null) return -1;
        Matcher m = Pattern.compile("name=\"" + name + "\" content=\"(\\d+)\"").matcher(html);
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    private static String readAll(InputStream in) throws java.io.IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n, total = 0;
        while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > MAX_BYTES) throw new java.io.IOException("too large");
            out.write(buf, 0, n);
        }
        in.close();
        return out.toString("UTF-8");
    }

    private String bundled() {
        try { return readAll(getAssets().open("index.html")); } catch (Exception e) { return null; }
    }

    private String cached() {
        try {
            File f = cacheFile();
            return f.exists() ? readAll(new FileInputStream(f)) : null;
        } catch (Exception e) { return null; }
    }

    /** Shows the newest usable content: downloaded copy or the one inside the APK. */
    private int shownVersion = -1;
    private void loadContent() {
        String b = bundled(), c = cached();
        String html = b;
        if (c != null && meta(c, "ff2-version") > meta(b, "ff2-version")
                && meta(c, "ff2-min-native") <= NATIVE_VERSION) html = c;
        shownVersion = meta(html, "ff2-version");
        web.loadDataWithBaseURL("file:///android_asset/", html, "text/html", "utf-8", null);
    }

    private void checkForUpdate() {
        if (UPDATE_URL.isEmpty() || UPDATE_URL.startsWith("__")) return;
        long now = System.currentTimeMillis();
        if (now - lastCheck < 10 * 60 * 1000) return;
        lastCheck = now;
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    HttpURLConnection con = (HttpURLConnection) new URL(UPDATE_URL + "?t=" + System.currentTimeMillis()).openConnection();
                    con.setUseCaches(false);
                    con.setConnectTimeout(8000);
                    con.setReadTimeout(15000);
                    if (con.getResponseCode() != 200) return;
                    String html = readAll(con.getInputStream());
                    int v = meta(html, "ff2-version");
                    if (v <= shownVersion || meta(html, "ff2-min-native") > NATIVE_VERSION
                            || !html.contains("AndroidApp")) return;
                    File tmp = new File(getFilesDir(), "index.html.tmp");
                    FileOutputStream fo = new FileOutputStream(tmp);
                    fo.write(html.getBytes("UTF-8"));
                    fo.close();
                    if (!tmp.renameTo(cacheFile())) return;
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            web.evaluateJavascript("window.appUpdateReady&&appUpdateReady()", null);
                        }
                    });
                } catch (Exception ignored) { }
            }
        }).start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) checkForUpdate();
    }

    private void toast(final String msg) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show();
            }
        });
    }

    private class Bridge {
        @JavascriptInterface
        public void speak(String text, String acc, float rate) {
            if (!ttsReady) {
                toast("Hlas sa ešte pripravuje, skús o chvíľu.");
                return;
            }
            applyVoice(acc == null ? "GB" : acc, rate > 0 ? rate : 0.8f);
            if (!ttsLangOk) {
                toast("V telefóne chýba tento anglický hlas. Nastavenia → Prevod textu na reč.");
            }
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ff2");
        }

        @JavascriptInterface
        public void applyUpdate() {
            justUpdated = true;
            runOnUiThread(new Runnable() { @Override public void run() { loadContent(); } });
        }

        @JavascriptInterface
        public boolean justUpdated() {
            boolean j = justUpdated;
            justUpdated = false;
            return j;
        }

        @JavascriptInterface
        public int nativeVersion() { return NATIVE_VERSION; }

        @JavascriptInterface
        public String load() {
            return prefs.getString("state", null);
        }

        @JavascriptInterface
        public void save(String json) {
            prefs.edit().putString("state", json).apply();
        }
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("appBack()", new android.webkit.ValueCallback<String>() {
            @Override public void onReceiveValue(String v) {
                if (!"true".equals(v)) finish();
            }
        });
    }

    @Override
    protected void onDestroy() {
        if (tts != null) tts.shutdown();
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
