package com.tallerdeespejos.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.Manifest;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.core.content.FileProvider;
import androidx.webkit.WebViewAssetLoader;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/** Envuelve la app web (assets/www) en una WebView a pantalla completa. */
public class MainActivity extends Activity {
    // El cargador quita el prefijo "/assets/" y busca el resto dentro de la carpeta assets del APK.
    private static final String INICIO = "https://appassets.androidplatform.net/assets/www/index.html";
    private static final int ELEGIR_ARCHIVO = 7;
    private static final int PERMISO_CAMARA = 8;

    private WebView web;
    private ValueCallback<Uri[]> esperaArchivos;
    private PermissionRequest esperaCamara;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        FrameLayout raiz = new FrameLayout(this);
        raiz.setBackgroundColor(0xFF131312);
        web = new WebView(this);
        raiz.addView(web);
        setContentView(raiz);

        // Deja espacio para la barra de estado y la de navegación (Android 15 dibuja de borde a borde).
        raiz.setOnApplyWindowInsetsListener((v, in) -> {
            int arriba, abajo, izq, der;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets b = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime() | WindowInsets.Type.displayCutout());
                arriba = b.top; abajo = b.bottom; izq = b.left; der = b.right;
            } else {
                arriba = in.getSystemWindowInsetTop(); abajo = in.getSystemWindowInsetBottom();
                izq = in.getSystemWindowInsetLeft(); der = in.getSystemWindowInsetRight();
            }
            v.setPadding(izq, arriba, der, abajo);
            return in;
        });

        final WebViewAssetLoader cargador = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setAllowFileAccess(false);
        ws.setAllowContentAccess(true);
        ws.setMediaPlaybackRequiresUserGesture(true);
        ws.setTextZoom(100);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest req) {
                return cargador.shouldInterceptRequest(req.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                Uri u = req.getUrl();
                if ("appassets.androidplatform.net".equals(u.getHost())) return false;
                // Enlaces externos (por ejemplo, créditos de PDF.js) se abren en el navegador.
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignorada) { }
                return true;
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(PermissionRequest req) {
                // Solo se concede la cámara (para el «Reflejo real»), y solo a la propia app.
                boolean esCamara = false;
                for (String r : req.getResources()) if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(r)) esCamara = true;
                if (!esCamara || !"appassets.androidplatform.net".equals(req.getOrigin().getHost())) { req.deny(); return; }
                runOnUiThread(() -> {
                    if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        req.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});
                    } else {
                        if (esperaCamara != null) esperaCamara.deny();
                        esperaCamara = req;
                        requestPermissions(new String[]{Manifest.permission.CAMERA}, PERMISO_CAMARA);
                    }
                });
            }

            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (esperaArchivos != null) esperaArchivos.onReceiveValue(null);
                esperaArchivos = cb;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                boolean soloImagenes = true;
                for (String t : p.getAcceptTypes()) {
                    for (String parte : t.split(",")) {
                        if (!parte.trim().startsWith("image/")) soloImagenes = false;
                    }
                }
                i.setType(soloImagenes ? "image/*" : "*/*");
                if (p.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE) i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                try {
                    startActivityForResult(Intent.createChooser(i, "Elegir archivo"), ELEGIR_ARCHIVO);
                } catch (Exception e) {
                    esperaArchivos = null;
                    return false;
                }
                return true;
            }
        });

        web.addJavascriptInterface(new Puente(), "AndroidApp");
        if (estado != null) web.restoreState(estado); else web.loadUrl(INICIO);
    }

    @Override
    protected void onActivityResult(int codigo, int resultado, Intent datos) {
        if (codigo != ELEGIR_ARCHIVO || esperaArchivos == null) { super.onActivityResult(codigo, resultado, datos); return; }
        Uri[] elegidos = null;
        if (resultado == RESULT_OK && datos != null) {
            ClipData varios = datos.getClipData();
            if (varios != null) {
                elegidos = new Uri[varios.getItemCount()];
                for (int i = 0; i < varios.getItemCount(); i++) elegidos[i] = varios.getItemAt(i).getUri();
            } else if (datos.getData() != null) {
                elegidos = new Uri[]{datos.getData()};
            }
        }
        esperaArchivos.onReceiveValue(elegidos);
        esperaArchivos = null;
    }

    @Override
    public void onRequestPermissionsResult(int codigo, String[] permisos, int[] resultados) {
        if (codigo != PERMISO_CAMARA || esperaCamara == null) return;
        if (resultados.length > 0 && resultados[0] == PackageManager.PERMISSION_GRANTED)
            esperaCamara.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});
        else esperaCamara.deny();
        esperaCamara = null;
    }

    @Override
    protected void onSaveInstanceState(Bundle estado) {
        super.onSaveInstanceState(estado);
        web.saveState(estado);
    }

    @Override
    public void onBackPressed() {
        // Cierra primero la ventana de consejos o el lienzo ampliado; si no hay nada abierto, sale.
        web.evaluateJavascript(
                "(function(){var d=document.getElementById('help');if(d&&d.open){d.close();return 1}" +
                "if(document.body.classList.contains('big')){document.getElementById('zbig').click();return 1}return 0})()",
                r -> { if (!"1".equals(r)) MainActivity.super.onBackPressed(); });
    }

    /** Funciones que la página llama como window.AndroidApp. */
    private class Puente {
        @JavascriptInterface
        public boolean save(String nombre, String tipo, String base64) {
            try {
                byte[] datos = Base64.decode(base64, Base64.DEFAULT);
                String limpio = nombre.replaceAll("[\\\\/:*?\"<>|]", "-");
                guardarEnDescargas(limpio, tipo, datos);
                File copia = new File(new File(getCacheDir(), "compartir"), limpio);
                copia.getParentFile().mkdirs();
                try (OutputStream o = new FileOutputStream(copia)) { o.write(datos); }
                runOnUiThread(() -> avisarGuardado(limpio, tipo, copia));
                return true;
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "No se pudo guardar el archivo.", Toast.LENGTH_LONG).show());
                return false;
            }
        }
    }

    private void guardarEnDescargas(String nombre, String tipo, byte[] datos) throws Exception {
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Downloads.DISPLAY_NAME, nombre);
            cv.put(MediaStore.Downloads.MIME_TYPE, tipo);
            cv.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Taller de espejos");
            Uri u = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
            if (u == null) throw new Exception("sin destino");
            try (OutputStream o = getContentResolver().openOutputStream(u)) { o.write(datos); }
        } else {
            try {
                File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Taller de espejos");
                dir.mkdirs();
                try (OutputStream o = new FileOutputStream(new File(dir, nombre))) { o.write(datos); }
            } catch (Exception sinPermiso) {
                // Android 7 a 9 sin permiso: se guarda en la carpeta de la app (igual se puede compartir).
                try (OutputStream o = new FileOutputStream(new File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), nombre))) { o.write(datos); }
            }
        }
    }

    private void avisarGuardado(String nombre, String tipo, File copia) {
        new AlertDialog.Builder(this)
                .setTitle("Archivo guardado")
                .setMessage(nombre + "\n\nEstá en Descargas › Taller de espejos. Puedes enviarlo a tu computadora o al plotter con «Compartir».")
                .setPositiveButton("Compartir", (d, w) -> {
                    Uri u = FileProvider.getUriForFile(this, getPackageName() + ".archivos", copia);
                    Intent i = new Intent(Intent.ACTION_SEND).setType(tipo).putExtra(Intent.EXTRA_STREAM, u)
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(i, "Compartir archivo"));
                })
                .setNegativeButton("Listo", null)
                .show();
    }
}
