package com.crimson.touch.media.manga.reader

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import coil3.asDrawable
import coil3.imageLoader
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.Disposable
import coil3.request.ImageRequest
import coil3.size.Size
import com.crimson.touch.R
import com.crimson.touch.media.parsers.MangaImage

class ReaderThumbnailAdapter(
    private val images: List<MangaImage>,
    private val onClick: (Int) -> Unit
) : RecyclerView.Adapter<ReaderThumbnailAdapter.Holder>() {

    private var selected = 0

    class Holder(val image: ImageView) : RecyclerView.ViewHolder(image) {
        var request: Disposable? = null
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val image = ImageView(parent.context).apply {
            layoutParams = RecyclerView.LayoutParams(dp(parent, 52), dp(parent, 64)).also {
                it.marginEnd = dp(parent, 8)
            }
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = GradientDrawable().apply {
                setColor(Color.rgb(28, 28, 32))
                cornerRadius = dp(parent, 8).toFloat()
            }
            clipToOutline = true
        }
        return Holder(image)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val image = images[position]
        holder.image.contentDescription = "Page ${position + 1}"
        if (position == selected) {
            holder.image.foreground = ContextCompat.getDrawable(holder.image.context, R.drawable.bg_thumbnail_selected)
        } else {
            holder.image.foreground = GradientDrawable().apply {
                cornerRadius = dp(holder.image, 8).toFloat()
                setColor(Color.TRANSPARENT)
                setStroke(dp(holder.image, 1), Color.argb(64, 255, 255, 255))
            }
        }

        holder.image.setOnClickListener { onClick(position) }

        val headers = NetworkHeaders.Builder().apply {
            image.headers?.forEach { (key, value) -> add(key, value) }
        }.build()

        holder.request?.dispose()
        holder.request = holder.image.context.imageLoader.enqueue(
            ImageRequest.Builder(holder.image.context)
                .data(image.url)
                .size(
                    Size(
                        holder.image.layoutParams.width.coerceAtLeast(dp(holder.image, 52)),
                        holder.image.layoutParams.height.coerceAtLeast(dp(holder.image, 64))
                    )
                )
                .httpHeaders(headers)
                .target(
                    onSuccess = { result -> holder.image.setImageDrawable(result.asDrawable(holder.image.resources)) },
                    onError = { holder.image.setImageDrawable(null) }
                )
                .build()
        )
    }

    override fun getItemCount(): Int = images.size

    override fun onViewRecycled(holder: Holder) {
        holder.request?.dispose()
        holder.request = null
        holder.image.setImageDrawable(null)
        super.onViewRecycled(holder)
    }

    fun select(index: Int) {
        if (index !in images.indices || index == selected) return
        val previous = selected
        selected = index
        notifyItemChanged(previous)
        notifyItemChanged(selected)
    }

    private fun dp(view: ViewGroup, value: Int): Int = (value * view.resources.displayMetrics.density).toInt()
    private fun dp(view: ImageView, value: Int): Int = (value * view.resources.displayMetrics.density).toInt()
}
