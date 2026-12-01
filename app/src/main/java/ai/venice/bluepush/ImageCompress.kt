package ai.venice.bluepush

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File

object ImageCompress {

    fun shrink(ctx: Context, uri: Uri, out: File) {
        val probe = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)!!.use {
            BitmapFactory.decodeStream(it, null, probe)
        }
        var scale = 1
        while (probe.outWidth / scale > 1280) scale *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = scale }
        val bmp = ctx.contentResolver.openInputStream(uri)!!.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: return
        out.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 80, it) }
        bmp.recycle()
    }
}
