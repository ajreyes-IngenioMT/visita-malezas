package com.ingeniomt.visitasmalezas;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.webkit.GeolocationPermissions;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.core.content.FileProvider;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Visitas de Malezas · Ingenio Madre Tierra
 * La aplicación es la misma página web (GitHub Pages) dentro de un WebView.
 * Lo que aporta el APK: ícono propio, GPS, cámara para las fotos del campo y
 * el modo sin señal (el service worker de la página guarda todo).
 */
public class MainActivity extends Activity {

    private static final int PEDIR_PERMISOS = 1;
    private static final int ELEGIR_FOTO = 2;

    private WebView web;
    private ValueCallback<Uri[]> esperaFoto;
    private Uri fotoCamara;
    private GeolocationPermissions.Callback esperaGps;
    private String origenGps;

    @Override
    protected void onCreate(Bundle guardado) {
        super.onCreate(guardado);
        web = new WebView(this);
        setContentView(web);

        WebSettings w = web.getSettings();
        w.setJavaScriptEnabled(true);
        w.setDomStorageEnabled(true);
        w.setDatabaseEnabled(true);
        w.setGeolocationEnabled(true);
        w.setAllowFileAccess(false);
        w.setMediaPlaybackRequiresUserGesture(true);
        w.setCacheMode(WebSettings.LOAD_DEFAULT);
        /* la página reconoce que corre dentro de la app por esta marca */
        w.setUserAgentString(w.getUserAgentString() + " VisitasMalezas/" + BuildConfig.VERSION_NAME);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                Uri u = req.getUrl();
                String app = Uri.parse(BuildConfig.URL_APP).getHost();
                /* lo que no es la app (PDF en Drive, el APK, correos) se abre afuera */
                if (u.getHost() != null && u.getHost().equalsIgnoreCase(app)) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { /* sin app para abrirlo */ }
                return true;
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onGeolocationPermissionsShowPrompt(String origen, GeolocationPermissions.Callback cb) {
                if (tiene(Manifest.permission.ACCESS_FINE_LOCATION)) { cb.invoke(origen, true, false); return; }
                esperaGps = cb; origenGps = origen;
                requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION}, PEDIR_PERMISOS);
            }

            @Override
            public void onPermissionRequest(PermissionRequest req) {
                req.deny();   // la página no usa cámara en vivo ni micrófono
            }

            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (esperaFoto != null) esperaFoto.onReceiveValue(null);
                esperaFoto = cb;
                if (!tiene(Manifest.permission.CAMERA)) {
                    requestPermissions(new String[]{Manifest.permission.CAMERA}, PEDIR_PERMISOS);
                }
                abrirSelector(p);
                return true;
            }
        });

        if (guardado != null) web.restoreState(guardado);
        else web.loadUrl(BuildConfig.URL_APP);
    }

    /** Cámara (si hay permiso) más la galería o los archivos, en un mismo selector. */
    private void abrirSelector(WebChromeClient.FileChooserParams p) {
        List<Intent> extras = new ArrayList<>();
        fotoCamara = null;
        boolean imagen = false;
        for (String t : p.getAcceptTypes()) if (t != null && t.startsWith("image")) imagen = true;
        if (imagen && tiene(Manifest.permission.CAMERA)) {
            try {
                File dir = new File(getCacheDir(), "fotos");
                if (!dir.exists()) dir.mkdirs();
                File f = File.createTempFile("visita_", ".jpg", dir);
                fotoCamara = FileProvider.getUriForFile(this, getPackageName() + ".fotos", f);
                Intent cam = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                cam.putExtra(MediaStore.EXTRA_OUTPUT, fotoCamara);
                cam.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                extras.add(cam);
            } catch (Exception e) { fotoCamara = null; }
        }
        Intent elegir = p.createIntent();
        if (p.getMode() == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE) {
            elegir.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        }
        /* si la página pidió la cámara directa (capture), se abre la cámara sola */
        Intent abrir;
        if (p.isCaptureEnabled() && !extras.isEmpty()) abrir = extras.get(0);
        else {
            abrir = Intent.createChooser(elegir, "Escoger");
            abrir.putExtra(Intent.EXTRA_INITIAL_INTENTS, extras.toArray(new Intent[0]));
        }
        try { startActivityForResult(abrir, ELEGIR_FOTO); }
        catch (Exception e) { esperaFoto.onReceiveValue(null); esperaFoto = null; }
    }

    @Override
    protected void onActivityResult(int pedido, int resultado, Intent datos) {
        if (pedido != ELEGIR_FOTO || esperaFoto == null) { super.onActivityResult(pedido, resultado, datos); return; }
        Uri[] res = null;
        if (resultado == RESULT_OK) {
            if (datos != null && datos.getClipData() != null) {
                int n = datos.getClipData().getItemCount();
                res = new Uri[n];
                for (int i = 0; i < n; i++) res[i] = datos.getClipData().getItemAt(i).getUri();
            } else if (datos != null && datos.getData() != null) {
                res = new Uri[]{datos.getData()};
            } else if (fotoCamara != null) {
                res = new Uri[]{fotoCamara};
            }
        }
        esperaFoto.onReceiveValue(res);
        esperaFoto = null;
    }

    @Override
    public void onRequestPermissionsResult(int pedido, String[] permisos, int[] concedidos) {
        if (esperaGps != null) {
            esperaGps.invoke(origenGps, tiene(Manifest.permission.ACCESS_FINE_LOCATION), false);
            esperaGps = null;
        }
    }

    private boolean tiene(String permiso) {
        return checkSelfPermission(permiso) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }

    @Override
    protected void onSaveInstanceState(Bundle estado) {
        super.onSaveInstanceState(estado);
        web.saveState(estado);
    }
}
