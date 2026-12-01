package ai.venice.bluepush

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var adapter: BluetoothAdapter
    private lateinit var picked: TextView
    private lateinit var etName: EditText
    private lateinit var etText: EditText
    private lateinit var sw: SwitchCompat
    private val media = mutableListOf<File>()
    private var audio: File? = null

    private val perms =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
            if (r.values.all { it }) start() else toast("अनुमति चाहिन्छ")
        }

    private val pickMedia =
        registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            uris.forEach { u ->
                val f = JobStore.copy(this, u, false)
                if (f.extension.lowercase() in setOf("mp4", "webm", "mkv")) {
                    media += f
                } else {
                    val small = File(f.parentFile, "c_${f.nameWithoutExtension}.jpg")
                    ImageCompress.shrink(this, u, small)
                    media += small
                }
            }
            refresh()
        }

    private val pickAudio =
        registerForActivityResult(ActivityResultContracts.GetContent()) { u ->
            u ?: return@registerForActivityResult
            audio = JobStore.copy(this, u, true)
            refresh()
        }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        setContentView(R.layout.activity_main)

        adapter = getSystemService(BluetoothManager::class.java).adapter
        picked = findViewById(R.id.picked)
        etName = findViewById(R.id.etName)
        etText = findViewById(R.id.etText)
        sw = findViewById(R.id.swOn)
        Log.sink = { l -> runOnUiThread { findViewById<TextView>(R.id.log).append("$l\n") } }

        etName.setText(getSharedPreferences("p", 0).getString("name", "Venice"))

        findViewById<View>(R.id.btnEnableBt).setOnClickListener {
            startActivity(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
        }
        findViewById<View>(R.id.btnPhoto).setOnClickListener {
            pickMedia.launch(arrayOf("image/*", "video/*"))
        }
        findViewById<View>(R.id.btnVoice).setOnClickListener { pickAudio.launch("audio/*") }

        sw.setOnCheckedChangeListener { _, on ->
            if (on) {
                getSharedPreferences("p", 0).edit()
                    .putString("name", etName.text.toString()).apply()
                ask()
            } else {
                stopService(Intent(this, BroadcastService::class.java))
            }
        }
    }

    override fun onResume() {
        super.onResume()
        findViewById<View>(R.id.btBanner).visibility =
            if (adapter.isEnabled) View.GONE else View.VISIBLE
    }

    private fun refresh() {
        picked.text = buildString {
            media.forEach { append("${it.name} (${it.length() / 1024} KB)\n") }
            audio?.let { append("आवाज: ${it.name} (${it.length() / 1024} KB)\n") }
            val total = media.sumOf { it.length() } + (audio?.length() ?: 0)
            append("\nजम्मा: ${total / 1024} KB")
            if (total > 3_000_000) append("  — धेरै ठूलो, accept rate घट्छ")
        }
    }

    private fun ask() {
        val need = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= 33) need += android.Manifest.permission.POST_NOTIFICATIONS
        if (Build.VERSION.SDK_INT >= 31) {
            need += android.Manifest.permission.BLUETOOTH_SCAN
            need += android.Manifest.permission.BLUETOOTH_CONNECT
        } else {
            need += android.Manifest.permission.ACCESS_FINE_LOCATION
        }
        perms.launch(need.toTypedArray())
    }

    private fun start() {
        if (!adapter.isEnabled) {
            toast("Bluetooth खोल्नुहोस्")
            sw.isChecked = false
            return
        }
        val html = HtmlBuilder.build(this, media, audio,
            etName.text.toString(), etText.text.toString())
        ContextCompat.startForegroundService(this,
            Intent(this, BroadcastService::class.java)
                .putExtra(BroadcastService.EXTRA_FILE, html.absolutePath))
        toast("System ON")
    }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()
}
