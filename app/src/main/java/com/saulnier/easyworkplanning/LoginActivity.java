package com.saulnier.easyworkplanning;

import android.content.Intent;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    private WebView loginWebView;
    private static final String LOGIN_URL = "https://app.easyatwork.com";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        loginWebView = findViewById(R.id.loginWebView);

        WebSettings settings = loginWebView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);

        // Réduire la consommation mémoire
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        settings.setMediaPlaybackRequiresUserGesture(true);

        loginWebView.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void receiveToken(String token) {
                if (token != null && !token.isEmpty() && !token.equals("null")) {
                    // Sauvegarder le token
                    getSharedPreferences("easywork_prefs", MODE_PRIVATE)
                            .edit()
                            .putString("bearer_token", token)
                            .apply();

                    // Fermer le WebView et aller sur MainActivity
                    runOnUiThread(() -> {
                        // Détruire le WebView pour libérer la mémoire
                        loginWebView.destroy();
                        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                        startActivity(intent);
                        finish(); // Ferme LoginActivity
                    });
                }
            }
        }, "Android");

        loginWebView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);

                loginWebView.evaluateJavascript(
                        "(function() {" +
                                "  var token = localStorage.getItem('token') || " +
                                "              localStorage.getItem('access_token') || " +
                                "              localStorage.getItem('jwt') || " +
                                "              localStorage.getItem('auth_token');" +
                                "  if(token) Android.receiveToken(token);" +
                                "})()",
                        null
                );
            }
        });

        loginWebView.loadUrl(LOGIN_URL);
    }

    @Override
    protected void onDestroy() {
        if (loginWebView != null) {
            loginWebView.destroy();
            loginWebView = null;
        }
        super.onDestroy();
    }
}