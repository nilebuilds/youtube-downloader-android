package com.hasuna.dl

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.hasuna.dl.core.*
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {
    private val io = Executors.newCachedThreadPool()
    private lateinit var link: EditText
    private lateinit var quality: Spinner
    private lateinit var bar: ProgressBar
    private lateinit var status: TextView
    private lateinit var btn: Button
    private lateinit var cancel: Button
    private lateinit var open: Button
    @Volatile private var currentId: String? = null
    private var engineOk = false
    private var engineError: String? = null

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        setContentView(R.layout.activity_main)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        findViewById<TextView>(R.id.title).text = getString(R.string.app_name)
        findViewById<TextView>(R.id.subtitle).text = getString(R.string.subtitle)
        findViewById<TextView>(R.id.note).text = getString(R.string.note)
        link = findViewById(R.id.link); quality = findViewById(R.id.quality)
        bar = findViewById(R.id.bar); status = findViewById(R.id.status)
        btn = findViewById(R.id.download); cancel = findViewById(R.id.cancel); open = findViewById(R.id.open)

        quality.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
            Quality.available().map { it.label })
        findViewById<Button>(R.id.paste).setOnClickListener { pasteFromClipboard() }
        btn.setOnClickListener { startDownload() }
        cancel.setOnClickListener { currentId?.let { id -> io.execute { Downloader.cancel(id) } } }

        intent?.takeIf { it.action == Intent.ACTION_SEND }?.getStringExtra(Intent.EXTRA_TEXT)
            ?.let { extractUrl(it) }?.let { link.setText(it) }

        io.execute {
            try {
                Downloader.init(this); engineOk = true
                val v = Downloader.updateEngine(this)
                runOnUiThread { if (v != null) status.text = getString(R.string.updated, v) }
            } catch (e: Throwable) { engineError = e.message ?: e.toString() }
        }
    }

    private fun pasteFromClipboard() {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val t = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
        link.setText(extractUrl(t) ?: t)
    }

    private fun startDownload() {
        if (Build.VERSION.SDK_INT < 29 &&
            checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), 1)
            status.text = getString(R.string.storage_perm); return
        }
        val raw = link.text.toString().trim()
        if (raw.isEmpty()) { status.text = getString(R.string.empty_link); return }
        val url = extractUrl(raw) ?: raw
        if (!SourceConfig.accepts(url)) { status.text = getString(R.string.bad_link, SourceConfig.displayName); return }
        val q = Quality.available()[quality.selectedItemPosition]
        val id = "dl-" + System.currentTimeMillis()
        currentId = id
        setBusy(true); status.text = getString(R.string.preparing); open.visibility = View.GONE
        io.execute {
            if (!engineOk) {
                try { Downloader.init(this); engineOk = true } catch (e: Throwable) {
                    runOnUiThread { setBusy(false); status.text = getString(R.string.engine_failed, e.message ?: e.toString()) }
                    return@execute
                }
            }
            val r = Downloader.run(this, url, q, id) { p, eta ->
                runOnUiThread {
                    bar.isIndeterminate = false; bar.progress = p
                    status.text = getString(R.string.progress_fmt, p, fmtEta(eta))
                }
            }
            runOnUiThread { setBusy(false); show(r) }
        }
    }

    private fun show(r: Outcome) {
        when (r) {
            is Outcome.Saved -> {
                bar.visibility = View.VISIBLE; bar.progress = 100
                status.text = getString(R.string.saved, r.name) + "\n" + (r.size / 1024 / 1024.0).let { String.format("%.1f MB", it) }
                r.uri?.let { u ->
                    open.visibility = View.VISIBLE
                    open.setOnClickListener {
                        runCatching {
                            startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(u,
                                if (r.name.endsWith("mp3") || r.name.endsWith("m4a")) "audio/*" else "video/*")
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                        }
                    }
                }
            }
            Outcome.Cancelled -> { bar.visibility = View.GONE; status.text = getString(R.string.cancelled) }
            is Outcome.Failed -> {
                bar.visibility = View.GONE
                status.text = when (r.kind) {
                    Outcome.Kind.LOGIN -> getString(R.string.need_login)
                    Outcome.Kind.BOT -> getString(R.string.bot_check)
                    Outcome.Kind.NETWORK -> getString(R.string.no_net)
                    else -> getString(R.string.failed, r.detail)
                }
            }
        }
    }

    private fun setBusy(b: Boolean) {
        btn.isEnabled = !b; cancel.visibility = if (b) View.VISIBLE else View.GONE
        bar.visibility = if (b) View.VISIBLE else bar.visibility
        if (b) { bar.isIndeterminate = true; bar.progress = 0 }
    }

    private fun fmtEta(s: Long) = if (s <= 0) "—" else if (s < 60) "${s}ث" else "${s / 60}د ${s % 60}ث"
}
