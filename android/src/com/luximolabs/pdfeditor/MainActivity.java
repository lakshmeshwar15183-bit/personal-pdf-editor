package com.luximolabs.pdfeditor;

import android.app.Activity;
import android.content.ClipData;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

public class MainActivity extends Activity {

    private WebView webView;
    private ValueCallback<Uri[]> fileCallback;
    private static final int FILE_CHOOSER = 1001;

    // Download bridge state
    private String dlName;
    private String dlMime;
    private ByteArrayOutputStream dlBuffer;

    private static final String DOWNLOAD_HOOK_JS =
        "(function(){"
        + "if(window.__dlHook)return;window.__dlHook=true;"
        + "document.addEventListener('click',function(e){"
        + "var a=e.target.closest?e.target.closest('a'):null;"
        + "if(!a||!a.href)return;"
        + "var isBlob=a.href.indexOf('blob:')===0;"
        + "var isData=a.href.indexOf('data:')===0;"
        + "if(!isBlob&&!isData)return;"
        + "if(!a.hasAttribute('download')&&!isBlob)return;"
        + "e.preventDefault();e.stopPropagation();"
        + "var name=a.getAttribute('download')||'download.pdf';"
        + "fetch(a.href).then(function(r){return r.blob();}).then(function(b){"
        + "return b.arrayBuffer().then(function(buf){"
        + "AndroidBridge.begin(name,b.type||'application/octet-stream');"
        + "var bytes=new Uint8Array(buf);var CH=393216;"
        + "for(var i=0;i<bytes.length;i+=CH){"
        + "var s='';var sub=bytes.subarray(i,Math.min(i+CH,bytes.length));"
        + "for(var j=0;j<sub.length;j+=32768){s+=String.fromCharCode.apply(null,sub.subarray(j,Math.min(j+32768,sub.length)));}"
        + "AndroidBridge.chunk(btoa(s));}"
        + "AndroidBridge.end();"
        + "});}).catch(function(err){AndroidBridge.fail(String(err));});"
        + "},true);"
        + "})();";

    public class Bridge {
        @JavascriptInterface
        public void begin(String name, String mime) {
            dlName = (name == null || name.trim().isEmpty()) ? "download.pdf" : name.trim();
            dlMime = (mime == null || mime.isEmpty()) ? "application/octet-stream" : mime;
            dlBuffer = new ByteArrayOutputStream();
        }

        @JavascriptInterface
        public void chunk(String b64) {
            try {
                if (dlBuffer != null && b64 != null) {
                    byte[] data = Base64.decode(b64, Base64.DEFAULT);
                    dlBuffer.write(data);
                }
            } catch (Exception ignored) { }
        }

        @JavascriptInterface
        public void end() {
            final byte[] data = dlBuffer == null ? new byte[0] : dlBuffer.toByteArray();
            final String name = dlName == null ? "download.pdf" : dlName;
            final String mime = dlMime == null ? "application/octet-stream" : dlMime;
            dlBuffer = null;
            runOnUiThread(new Runnable() {
                @Override public void run() { saveToDownloads(name, mime, data); }
            });
        }

        @JavascriptInterface
        public void fail(final String msg) {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    Toast.makeText(MainActivity.this, "Download failed: " + msg, Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    private void saveToDownloads(String name, String mime, byte[] data) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, name);
                values.put(MediaStore.Downloads.MIME_TYPE, mime);
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                ContentResolver resolver = getContentResolver();
                Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) throw new Exception("Could not create file");
                try (OutputStream out = resolver.openOutputStream(uri)) {
                    out.write(data);
                }
            } else {
                File dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                if (dir != null && !dir.exists()) dir.mkdirs();
                File f = new File(dir, name);
                try (FileOutputStream out = new FileOutputStream(f)) {
                    out.write(data);
                }
            }
            Toast.makeText(this, "Saved to Downloads: " + name, Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Save failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        webView.setLayoutParams(new ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(webView);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setSupportZoom(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        if (Build.VERSION.SDK_INT >= 26) {
            s.setSafeBrowsingEnabled(true);
        }

        webView.addJavascriptInterface(new Bridge(), "AndroidBridge");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri url = request.getUrl();
                String scheme = url.getScheme();
                if ("file".equals(scheme) || "blob".equals(scheme) || "data".equals(scheme)) {
                    return false;
                }
                // External links open in the browser app
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, url));
                } catch (Exception ignored) { }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                view.evaluateJavascript(DOWNLOAD_HOOK_JS, null);
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                if (fileCallback != null) {
                    fileCallback.onReceiveValue(null);
                }
                fileCallback = callback;
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                String[] types = params.getAcceptTypes();
                if (types != null && types.length > 0) {
                    java.util.List<String> clean = new java.util.ArrayList<>();
                    for (String t : types) {
                        if (t != null && t.contains("/")) clean.add(t.trim());
                    }
                    if (!clean.isEmpty()) {
                        intent.putExtra(Intent.EXTRA_MIME_TYPES,
                            clean.toArray(new String[0]));
                    }
                }
                if (params.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE) {
                    intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                }
                try {
                    startActivityForResult(intent, FILE_CHOOSER);
                } catch (Exception e) {
                    fileCallback = null;
                    return false;
                }
                return true;
            }
        });

        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_CHOOSER && fileCallback != null) {
            Uri[] results = null;
            if (resultCode == RESULT_OK && data != null) {
                ClipData clip = data.getClipData();
                if (clip != null && clip.getItemCount() > 0) {
                    results = new Uri[clip.getItemCount()];
                    for (int i = 0; i < clip.getItemCount(); i++) {
                        results[i] = clip.getItemAt(i).getUri();
                    }
                } else if (data.getData() != null) {
                    results = new Uri[]{ data.getData() };
                }
            }
            fileCallback.onReceiveValue(results);
            fileCallback = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
