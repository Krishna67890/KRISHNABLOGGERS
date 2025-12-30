package com.krishna.krishnabloggers;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.krishna.krishnabloggers.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private WebView webView;
    private SwipeRefreshLayout swipeRefreshLayout;
    private ProgressBar progressBar;
    private static final String URL = "https://krishnablogy.blogspot.com/";

    // Store the default user agent
    private String mobileUserAgent;
    // Common Desktop User Agent (Windows 10 Chrome)
    private static final String DESKTOP_USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Ensure volume keys control media volume
        setVolumeControlStream(AudioManager.STREAM_MUSIC);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);

        webView = findViewById(R.id.webview);
        swipeRefreshLayout = findViewById(R.id.swipe_refresh);
        progressBar = findViewById(R.id.progressBar);

        WebSettings webSettings = webView.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);
        webSettings.setDatabaseEnabled(true);
        webSettings.setUseWideViewPort(true);
        webSettings.setLoadWithOverviewMode(true);
        
        // Enable Zoom controls (essential for Desktop view)
        webSettings.setSupportZoom(true);
        webSettings.setBuiltInZoomControls(true);
        webSettings.setDisplayZoomControls(false);
        
        // Fix for audio issues: allow autoplay without gesture
        webSettings.setMediaPlaybackRequiresUserGesture(false);
        // Allow mixed content (HTTP audio/video on HTTPS site)
        webSettings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);

        // Save the default mobile user agent
        mobileUserAgent = webSettings.getUserAgentString();

        // Handle Offline/Online Cache logic
        if (isNetworkAvailable()) {
            webSettings.setCacheMode(WebSettings.LOAD_DEFAULT);
        } else {
            webSettings.setCacheMode(WebSettings.LOAD_CACHE_ELSE_NETWORK);
            Toast.makeText(this, "You are offline. Loading cached content.", Toast.LENGTH_LONG).show();
        }

        // Configure WebViewClient to handle redirects and external links
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                
                // Handle special schemes (mailto, tel, whatsapp, etc.)
                if (!url.startsWith("http://") && !url.startsWith("https://")) {
                    try {
                        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                        startActivity(intent);
                        return true;
                    } catch (Exception e) {
                        return true; 
                    }
                }
                
                // Check if the link is for your blog (keep in app)
                if (url.contains("krishnablogy.blogspot.com")) {
                    return false;
                }
                
                // For all other links (External "Visit Now" links), open in Browser
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                    startActivity(intent);
                    return true;
                } catch (Exception e) {
                    return false; // Fallback to WebView if external browser fails
                }
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                if (!swipeRefreshLayout.isRefreshing()) {
                    progressBar.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                swipeRefreshLayout.setRefreshing(false);
                progressBar.setVisibility(View.GONE);
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                super.onProgressChanged(view, newProgress);
                progressBar.setProgress(newProgress);
            }
        });

        webView.loadUrl(URL);

        // Configure SwipeRefreshLayout
        swipeRefreshLayout.setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                if (isNetworkAvailable()) {
                    webSettings.setCacheMode(WebSettings.LOAD_DEFAULT);
                    webView.reload();
                } else {
                    swipeRefreshLayout.setRefreshing(false);
                    Toast.makeText(MainActivity.this, "No internet connection", Toast.LENGTH_SHORT).show();
                }
            }
        });

        // FAB to share
        binding.fab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("text/plain");
                shareIntent.putExtra(Intent.EXTRA_TEXT, "Check out this amazing blog: " + webView.getUrl());
                startActivity(Intent.createChooser(shareIntent, "Share via"));
            }
        });
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager connectivityManager
                = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager != null) {
            NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
            return activeNetworkInfo != null && activeNetworkInfo.isConnected();
        }
        return false;
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_settings) {
            return true;
        } else if (id == R.id.action_desktop_mode) {
            item.setChecked(!item.isChecked());
            setDesktopMode(item.isChecked());
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    
    private void setDesktopMode(boolean enabled) {
        WebSettings webSettings = webView.getSettings();
        String currentUrl = webView.getUrl();
        
        if (enabled) {
            webSettings.setUserAgentString(DESKTOP_USER_AGENT);
            
            // Adjust URL for Blogger (force m=0 for desktop)
            if (currentUrl != null) {
                if (currentUrl.contains("?m=1")) {
                    currentUrl = currentUrl.replace("?m=1", "?m=0");
                } else if (currentUrl.contains("&m=1")) {
                    currentUrl = currentUrl.replace("&m=1", "&m=0");
                } else if (currentUrl.contains("blogspot.com") && !currentUrl.contains("m=")) {
                    // Append m=0 to force desktop if needed
                    currentUrl += (currentUrl.contains("?") ? "&" : "?") + "m=0";
                }
                webView.loadUrl(currentUrl);
            } else {
                webView.reload();
            }
        } else {
            webSettings.setUserAgentString(mobileUserAgent);
            
            // Adjust URL for Blogger (revert to m=1 for mobile)
            if (currentUrl != null) {
                if (currentUrl.contains("?m=0")) {
                    currentUrl = currentUrl.replace("?m=0", "?m=1");
                } else if (currentUrl.contains("&m=0")) {
                    currentUrl = currentUrl.replace("&m=0", "&m=1");
                }
                webView.loadUrl(currentUrl);
            } else {
                webView.reload();
            }
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if ((keyCode == KeyEvent.KEYCODE_BACK) && webView.canGoBack()) {
            webView.goBack();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}