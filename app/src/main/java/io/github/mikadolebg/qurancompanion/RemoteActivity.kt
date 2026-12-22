package io.github.mikadolebg.qurancompanion

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.TextView
import android.window.OnBackInvokedDispatcher

/**
 * A console's remote control: the page its service serves, so that the app does what the
 * console's version of Quran does, in the console's language.
 */
class RemoteActivity : Activity() {
    private lateinit var url: String
    private lateinit var page: WebView
    private lateinit var network: LocalNetwork
    /** The page is there, or on its way; false until a network, and once it failed to load. */
    private var loaded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_remote)
        keepClear(findViewById(R.id.band), findViewById(R.id.content))
        url = requireNotNull(intent.getStringExtra(URL))
        val name = intent.getStringExtra(NAME)
        title = name
        findViewById<TextView>(R.id.name).text = name
        findViewById<TextView>(R.id.gone_title).text = getString(R.string.gone, name)
        findViewById<TextView>(R.id.gone_how).text = getString(R.string.gone_how, getString(R.string.remote_path))
        findViewById<View>(R.id.back).setOnClickListener { finish() }
        findViewById<View>(R.id.retry).setOnClickListener { load() }
        page = findViewById(R.id.page)
        setUpPage()
        val manager = getSystemService(ConnectivityManager::class.java)
        network = LocalNetwork(this) { place ->
            // The page's own connections go through the consoles' network too.
            manager.bindProcessToNetwork(place?.network)
            if (!loaded) if (place != null) load() else showGone()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, ::back)
    }

    override fun onStart() {
        super.onStart()
        network.start()
        page.onResume()
    }

    override fun onStop() {
        super.onStop()
        page.onPause()
        network.stop()
        getSystemService(ConnectivityManager::class.java).bindProcessToNetwork(null)
    }

    override fun onDestroy() {
        super.onDestroy()
        (page.parent as ViewGroup).removeView(page)
        page.destroy()
    }

    @SuppressLint("SetJavaScriptEnabled") // the console's own page, and no other: see open()
    private fun setUpPage() {
        page.setBackgroundColor(getColor(R.color.background))
        page.settings.run {
            javaScriptEnabled = true
            // Where the page keeps its tab, its order and its filter.
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
        }
        page.webViewClient = object : WebViewClient() {
            /** Nothing but the console's page opens here. */
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                !request.url.toString().startsWith(url)

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) showGone()
            }

            override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
                if (request.isForMainFrame) showGone()
            }

            override fun onPageFinished(view: WebView, url: String) {
                findViewById<View>(R.id.loading).show(false)
                page.show(loaded)
            }

            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                recreate()
                return true
            }
        }
    }

    private fun load() {
        loaded = true
        findViewById<View>(R.id.gone).show(false)
        findViewById<View>(R.id.loading).show(true)
        page.loadUrl(url)
    }

    private fun showGone() {
        loaded = false
        findViewById<View>(R.id.loading).show(false)
        findViewById<View>(R.id.gone).show(true)
        page.show(false)
    }

    /** Back closes the page's settings when they are open, else goes back to the consoles. */
    private fun back() = page.evaluateJavascript(CLOSE_SETTINGS) { closed -> if (closed != "true") finish() }

    @Deprecated("Called before Android 13", ReplaceWith("back()"))
    @SuppressLint("GestureBackNavigation") // the callback of onCreate() is used from Android 13
    override fun onBackPressed() = back()

    companion object {
        private const val URL = "url"
        private const val NAME = "name"

        private const val CLOSE_SETTINGS =
            "(() => { const open = document.querySelector('dialog[open]'); open?.close(); return !!open; })()"

        fun intent(context: Context, console: Console): Intent = Intent(context, RemoteActivity::class.java)
            .putExtra(URL, console.url)
            .putExtra(NAME, console.name)
    }
}
