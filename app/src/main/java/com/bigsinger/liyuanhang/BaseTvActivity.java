package com.bigsinger.liyuanhang;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Toast;

import com.bigsinger.liyuanhang.ui.DpadNavigator;

import java.security.GeneralSecurityException;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;

import com.bigsinger.liyuanhang.data.SSLSocketFactoryCompat;

public abstract class BaseTvActivity extends Activity {
    protected final DpadNavigator navigator = new DpadNavigator();
    private static boolean legacyTlsConfigured;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configureLegacyTls();
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        immersive();
    }

    @Override protected void onResume() {
        super.onResume();
        immersive();
    }

    protected void immersive() {
        int flags =
                View.SYSTEM_UI_FLAG_FULLSCREEN |
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION |
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            flags |= View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
        }
        getWindow().getDecorView().setSystemUiVisibility(flags);
    }

    protected void message(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private static synchronized void configureLegacyTls() {
        if (legacyTlsConfigured || Build.VERSION.SDK_INT < Build.VERSION_CODES.JELLY_BEAN
                || Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) return;
        try {
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, null, null);
            HttpsURLConnection.setDefaultSSLSocketFactory(
                    new SSLSocketFactoryCompat(context.getSocketFactory()));
            legacyTlsConfigured = true;
        } catch (GeneralSecurityException ignored) {
            // Keep the platform default if a vendor ROM has no TLS 1.2 provider.
        }
    }
}
