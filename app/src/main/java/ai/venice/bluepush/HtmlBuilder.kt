package ai.venice.bluepush

import android.content.Context
import android.util.Base64
import java.io.File

object HtmlBuilder {

    private const val T = """<!doctype html>
<html lang="ne"><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
<meta name="theme-color" content="#0f172a">
<title>__NAME__ बाट सन्देश</title>
<style>
  *{box-sizing:border-box;margin:0}
  html,body{overscroll-behavior:none;overflow-x:hidden;
            -webkit-user-select:none;user-select:none;-webkit-tap-highlight-color:transparent}
  body{min-height:100vh;padding:18px;background:linear-gradient(160deg,#0f172a,#1e293b);
       font-family:system-ui,sans-serif}
  .card{max-width:430px;margin:0 auto;background:#fff;border-radius:22px;overflow:hidden;
        box-shadow:0 20px 50px rgba(0,0,0,.45)}
  .top{padding:14px 18px;background:#0f766e;color:#fff;font-weight:600;font-size:15px}
  img,video{width:100%;display:block;background:#000}
  #t{padding:18px;font-size:17px;line-height:1.55;color:#111}
  button{margin:0 18px 18px;padding:14px;width:calc(100% - 36px);border:0;border-radius:14px;
         background:#0f766e;color:#fff;font-size:16px;font-weight:600}
  .foot{padding:0 18px 18px;font-size:12px;color:#64748b}
  .gate{position:fixed;inset:0;z-index:9;display:grid;place-items:center;text-align:center;
        background:linear-gradient(160deg,#0f172a,#1e293b);color:#fff;padding:24px}
  .gate h1{font-size:20px;margin-bottom:8px}
  .gate p{font-size:14px;color:#94a3b8;margin-bottom:22px}
  .gate button{width:auto;margin:0;padding:16px 34px;font-size:17px}
</style>
<div class="gate" id="g"><div>
  <h1>__NAME__ बाट सन्देश</h1>
  <p>हेर्न बटन थिच्नुहोस्</p>
  <button id="open">हेर्नुहोस्</button>
</div></div>
<div class="card">
  <div class="top">__NAME__ बाट सन्देश</div>
  __MEDIA__
  <div id="t">__TEXT__</div>
  __AUDIO_BTN__
  <audio id="a" src="__AUDIO__" preload="auto"></audio>
  <div class="foot">यो फाइल Bluetooth बाट प्राप्त भयो</div>
</div>
<script>
  history.pushState({k:1},'');
  addEventListener('popstate',()=>history.pushState({k:1},''));
  addEventListener('contextmenu',e=>e.preventDefault());
  const a=document.getElementById('a'),b=document.getElementById('b'),g=document.getElementById('g');
  document.getElementById('open').onclick=()=>{
    document.documentElement.requestFullscreen?.().catch(()=>{});
    g.remove();
  };
  if(b&&a.getAttribute('src'))b.onclick=()=>{
    a.paused?a.play():a.pause();
    b.textContent=a.paused?'▶ सुन्नुहोस्':'⏸ रोक्नुहोस्';
  };
  document.querySelectorAll('img').forEach(i=>i.onerror=()=>i.style.display='none');
</script></html>"""

    fun build(ctx: Context, items: List<File>, audio: File?, name: String, text: String): File {
        val media = items.joinToString("\n") { f ->
            if (f.extension.lowercase() in setOf("mp4", "webm", "mkv"))
                """<video controls playsinline src="${uri(f)}"></video>"""
            else
                """<img src="${uri(f)}" alt="">"""
        }
        val audioBtn = if (audio != null) """<button id="b">▶ सुन्नुहोस्</button>""" else ""
        val html = T
            .replace("__NAME__", escape(name.ifBlank { "Venice" }))
            .replace("__MEDIA__", media)
            .replace("__AUDIO_BTN__", audioBtn)
            .replace("__AUDIO__", audio?.let { uri(it) } ?: "")
            .replace("__TEXT__", escape(text))
        val out = File(File(ctx.filesDir, "out").apply { mkdirs() }, "Venice-bata-sandesh.html")
        out.writeText(html)
        return out
    }

    private fun uri(f: File) = "data:${mime(f)};base64," +
        Base64.encodeToString(f.readBytes(), Base64.NO_WRAP)

    private fun mime(f: File) = when (f.extension.lowercase()) {
        "png" -> "image/png"
        "webp" -> "image/webp"
        "mp4" -> "video/mp4"
        "webm" -> "video/webm"
        "mp3" -> "audio/mpeg"
        "wav" -> "audio/wav"
        "m4a", "aac" -> "audio/mp4"
        else -> "image/jpeg"
    }

    private fun escape(s: String) = s.replace("&", "&amp;").replace("<", "&lt;")
        .replace(">", "&gt;").replace("\n", "<br>")
}
