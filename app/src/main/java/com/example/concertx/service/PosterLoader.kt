package com.example.concertx.service

import android.graphics.BitmapFactory
import android.widget.ImageView
import com.example.concertx.R

internal fun loadPoster(view: ImageView, path: String) {
    view.setImageDrawable(null)
    val context = view.context
    val imageName = path.substringAfterLast('/').substringBefore('?')
    val assetName = if ('.' in imageName) imageName else "$imageName.jpg"
    val drawableId = context.resources.getIdentifier(imageName.substringBeforeLast('.'), "drawable", context.packageName)
    if (drawableId != 0) {
        view.setImageResource(drawableId)
        return
    }
    runCatching { context.assets.open(assetName).use { view.setImageBitmap(BitmapFactory.decodeStream(it)) } }
        .onFailure { view.setBackgroundColor(context.getColor(R.color.cx_concert_lany)) }
}
