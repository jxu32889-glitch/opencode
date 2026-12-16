package dev.example.downloadcenter

import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.Executors

private const val DEFAULT_CATALOG = "https://f-droid.org/repo/index-v1.json"

class MainActivity : Activity() {
    private val http = OkHttpClient()
    private val executor = Executors.newCachedThreadPool()
    private val preferences by lazy { getSharedPreferences("download-center", MODE_PRIVATE) }
    private lateinit var source: EditText
    private lateinit var filter: EditText
    private lateinit var content: LinearLayout
    private lateinit var status: TextView
    private var allApps: List<CatalogApp> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
        loadCatalog()
    }

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        val paddingLeft = root.paddingLeft
        val paddingTop = root.paddingTop
        val paddingRight = root.paddingRight
        val paddingBottom = root.paddingBottom
        WindowCompat.setDecorFitsSystemWindows(window, false)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                paddingLeft + bars.left,
                paddingTop + bars.top,
                paddingRight + bars.right,
                paddingBottom + bars.bottom,
            )
            insets
        }
        root.addView(TextView(this).apply {
            text = "Download Center"
            textSize = 24f
        })
        root.addView(TextView(this).apply {
            text = "APKs are saved in this app's private storage only. This prototype does not install or run them."
            textSize = 14f
            setPadding(0, dp(8), 0, dp(12))
        })
        source = EditText(this).apply {
            hint = "HTTPS catalog URL"
            setSingleLine(true)
            setText(preferences.getString("catalog_url", DEFAULT_CATALOG))
        }
        root.addView(source, matchWidth())
        filter = EditText(this).apply {
            hint = "Filter apps by name or package"
            setSingleLine(true)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) { renderApps(s?.toString().orEmpty()) }
            })
        }
        root.addView(filter, matchWidth())
        root.addView(Button(this).apply {
            text = "Load catalog"
            setOnClickListener {
                preferences.edit().putString("catalog_url", source.text.toString().trim()).apply()
                loadCatalog()
            }
        }, matchWidth())
        status = TextView(this).apply { setPadding(0, dp(8), 0, dp(8)) }
        root.addView(status, matchWidth())
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }

    private fun loadCatalog() {
        val url = source.text.toString().trim()
        if (!isHttps(url)) {
            showMessage("Catalog URL must use HTTPS.")
            return
        }
        showMessage("Loading catalog…")
        executor.execute {
            val result = runCatching {
                http.newCall(Request.Builder().url(url).build()).execute().use { response ->
                    check(response.isSuccessful) { "Catalog request failed: HTTP ${response.code}" }
                    parseCatalog(response.body?.string() ?: error("Catalog response was empty"))
                }
            }
            runOnUiThread {
                result.onSuccess { apps ->
                    allApps = apps
                    renderApps(filter.text.toString())
                }.onFailure { error ->
                    showMessage(error.message ?: "Could not load catalog.")
                }
            }
        }
    }

    private fun parseCatalog(body: String): List<CatalogApp> {
        if (body.trimStart().startsWith("[")) {
            val apps = JSONArray(body)
            return (0 until apps.length()).map { index ->
                val item = apps.getJSONObject(index)
                CatalogApp(
                    name = item.getString("name").requireText("name"),
                    packageName = item.getString("pkg").requirePackage(),
                    version = item.getString("ver").requireText("ver"),
                    icon = item.optString("icon").takeIf(String::isNotBlank)?.requireHttps("icon"),
                    apk = item.getString("apk").requireHttps("apk"),
                    sha256 = item.optString("sha256").takeIf(String::isNotBlank)?.requireSha256(),
                )
            }
        }
        val json = JSONObject(body)
        require(json.has("apps") && json.has("packages") && json.has("repo")) {
            "Expected an app array or an F-Droid index-v1 catalog."
        }
        return parseFDroidIndex(json)
    }

    private fun parseFDroidIndex(index: JSONObject): List<CatalogApp> {
        val repo = index.getJSONObject("repo")
        val base = repo.getString("address").requireHttps("repo.address").trimEnd('/')
        val packages = index.getJSONObject("packages")
        val apps = index.getJSONArray("apps")
        return (0 until apps.length()).mapNotNull { appIndex ->
            val app = apps.getJSONObject(appIndex)
            val packageName = app.optString("packageName").takeIf(String::isNotBlank) ?: return@mapNotNull null
            val versions = packages.optJSONArray(packageName) ?: return@mapNotNull null
            val latest = (0 until versions.length())
                .map(versions::getJSONObject)
                .maxByOrNull { it.optLong("versionCode") }
                ?: return@mapNotNull null
            val apkName = latest.optString("apkName").takeIf(String::isNotBlank) ?: return@mapNotNull null
            val iconPath = app.optString("icon").takeIf(String::isNotBlank)
            val hash = latest.optString("hash").takeIf {
                latest.optString("hashType").equals("sha256", ignoreCase = true) && it.isNotBlank()
            }
            CatalogApp(
                name = app.optString("name").ifBlank { packageName }.requireText("name"),
                packageName = packageName.requirePackage(),
                version = latest.optString("versionName").ifBlank {
                    app.optString("suggestedVersionName", "unknown")
                }.requireText("version"),
                icon = iconPath?.let { resolveRepoPath(base, it).requireHttps("icon") },
                apk = resolveRepoPath(base, apkName).requireHttps("apk"),
                sha256 = hash?.requireSha256(),
            )
        }
    }

    private fun resolveRepoPath(base: String, path: String): String {
        require(!path.startsWith("http://") && !path.startsWith("//")) { "Repository paths must be relative HTTPS URLs." }
        val resolved = Uri.parse("$base/${path.trimStart('/')}")
        require(resolved.scheme == "https" && resolved.host == Uri.parse(base).host) {
            "Repository file URL is outside the configured HTTPS host."
        }
        return resolved.toString()
    }

    private fun renderApps(query: String) {
        val needle = query.trim()
        val apps = if (needle.isEmpty()) allApps else allApps.filter { app ->
            app.name.contains(needle, ignoreCase = true) ||
                app.packageName.contains(needle, ignoreCase = true) ||
                app.version.contains(needle, ignoreCase = true)
        }
        content.removeAllViews()
        apps.forEach(::addApp)
        when {
            allApps.isEmpty() -> showMessage("No apps available")
            apps.isEmpty() -> showMessage("No matching apps")
            else -> showMessage("${apps.size} of ${allApps.size} apps shown")
        }
    }

    private fun addApp(app: CatalogApp) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, dp(8))
        }
        val icon = ImageView(this).apply {
            contentDescription = "${app.name} icon"
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        row.addView(icon, LinearLayout.LayoutParams(dp(48), dp(48)))
        app.icon?.let { loadIcon(it, icon) }

        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, dp(8), 0)
        }
        details.addView(TextView(this).apply {
            text = app.name
            textSize = 16f
        })
        details.addView(TextView(this).apply {
            text = "${app.packageName} · ${app.version}"
            textSize = 12f
        })
        val progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            visibility = View.GONE
        }
        val download = Button(this).apply {
            text = "Download"
            setOnClickListener { downloadToPrivateStorage(app, this, progress) }
        }
        details.addView(progress, matchWidth())
        row.addView(details, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(download)
        content.addView(row, matchWidth())
    }

    private fun loadIcon(url: String, view: ImageView) {
        executor.execute {
            runCatching {
                http.newCall(Request.Builder().url(url).build()).execute().use { response ->
                    if (!response.isSuccessful) null
                    else response.body?.byteStream()?.use { stream -> BitmapFactory.decodeStream(stream) }
                }
            }.onSuccess { bitmap ->
                if (bitmap == null) {
                    showMessage("Icon unavailable for ${view.contentDescription}.")
                } else {
                    runOnUiThread { view.setImageBitmap(bitmap) }
                }
            }.onFailure { error ->
                Log.w("DownloadCenter", "Could not load ${view.contentDescription}.", error)
                showMessage("Icon unavailable for ${view.contentDescription}.")
            }
        }
    }

    private fun downloadToPrivateStorage(app: CatalogApp, button: Button, progress: ProgressBar) {
        button.isEnabled = false
        button.text = "Downloading…"
        progress.visibility = View.VISIBLE
        executor.execute {
            val result = runCatching {
                val directory = File(filesDir, "apks").apply { mkdirs() }
                val safeVersion = app.version.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80)
                val target = File(directory, "${app.packageName}-$safeVersion.apk")
                val temporary = File(directory, "${target.name}.part")
                val digest = MessageDigest.getInstance("SHA-256")
                http.newCall(Request.Builder().url(app.apk).build()).execute().use { response ->
                    check(response.isSuccessful) { "APK download failed: HTTP ${response.code}" }
                    val body = response.body ?: error("APK response was empty")
                    val total = body.contentLength()
                    if (total <= 0) runOnUiThread { progress.isIndeterminate = true }
                    body.byteStream().use { input ->
                        FileOutputStream(temporary).use { output ->
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            var read = input.read(buffer)
                            var downloaded = 0L
                            while (read >= 0) {
                                if (read > 0) {
                                    output.write(buffer, 0, read)
                                    digest.update(buffer, 0, read)
                                    downloaded += read
                                    if (total > 0) {
                                        val percent = (downloaded * 100 / total).toInt()
                                        runOnUiThread { progress.progress = percent }
                                    }
                                }
                                read = input.read(buffer)
                            }
                        }
                    }
                }
                app.sha256?.let { expected ->
                    check(digest.digest().joinToString("") { "%02x".format(it) }.equals(expected, true)) {
                        "APK SHA-256 does not match the catalog."
                    }
                }
                check(temporary.renameTo(target)) { "Could not save downloaded APK." }
                val archive = if (Build.VERSION.SDK_INT >= 33) {
                    packageManager.getPackageArchiveInfo(target.path, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.getPackageArchiveInfo(target.path, 0)
                }
                check(archive?.packageName == app.packageName) {
                    "Downloaded APK package does not match ${app.packageName}."
                }
                target
            }
            runOnUiThread {
                button.isEnabled = result.isFailure
                button.text = if (result.isSuccess) "Saved" else "Download"
                progress.visibility = View.GONE
                progress.isIndeterminate = false
                progress.progress = 0
                result.onSuccess {
                    showMessage("${app.name} APK saved privately. It was not installed.")
                }.onFailure { error ->
                    showMessage(error.message ?: "APK download failed.")
                }
            }
        }
    }

    private fun showMessage(message: String) {
        runOnUiThread { status.text = message }
    }

    private fun isHttps(value: String) = runCatching {
        Uri.parse(value).let { it.scheme == "https" && !it.host.isNullOrBlank() }
    }.getOrDefault(false)
    private fun String.requireHttps(field: String) = also {
        require(isHttps(it)) { "$field must use HTTPS." }
    }
    private fun String.requireText(field: String) = also {
        require(it.isNotBlank()) { "$field cannot be empty." }
    }
    private fun String.requirePackage() = also {
        require(Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$").matches(it)) {
            "Invalid Android package name."
        }
    }
    private fun String.requireSha256() = also {
        require(Regex("^[a-fA-F0-9]{64}$").matches(it)) { "Invalid SHA-256 value." }
    }
    private fun matchWidth() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private data class CatalogApp(
        val name: String,
        val packageName: String,
        val version: String,
        val icon: String?,
        val apk: String,
        val sha256: String?,
    )
}
