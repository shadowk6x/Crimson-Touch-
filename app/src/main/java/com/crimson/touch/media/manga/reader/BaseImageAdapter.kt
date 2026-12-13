package com.crimson.touch.media.manga.reader

import android.app.Dialog
import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import com.crimson.touch.databinding.ItemMangaPageBinding
import com.crimson.touch.media.parsers.MangaImage
import com.davemorrissey.labs.subscaleview.ImageSource
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext

class BaseImageAdapter(
    private val activity: AppCompatActivity,
    private val images: List<MangaImage>,
    private val isPaged: Boolean = false,
    private var fitToWidth: Boolean = true,
    private val cropBorders: Boolean = false,
    private val pageSpacingPx: Int = 0,
    private val horizontalPages: Boolean = false,
    private val rotationDegrees: Float = 0f,
    private val highColor: Boolean = true,
    private val openImageOnLongPress: Boolean = false,
    private val onPageTap: () -> Unit
) : RecyclerView.Adapter<BaseImageAdapter.PageViewHolder>() {

    init {
        SubsamplingScaleImageView.setPreferredBitmapConfig(
            if (highColor) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565
        )
    }

    fun setFitToWidth(value: Boolean) {
        if (fitToWidth == value) return
        fitToWidth = value
        notifyDataSetChanged()
    }

    class PageViewHolder(val binding: ItemMangaPageBinding) : RecyclerView.ViewHolder(binding.root) {
        var loadJob: Job? = null
        var imageFile: java.io.File? = null
        var bindVersion: Long = 0L
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageViewHolder {
        val binding = ItemMangaPageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return PageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PageViewHolder, position: Int) {
        val image = images.getOrNull(position) ?: return
        val pageNumber = position + 1
        val bindVersion = ++holder.bindVersion
        val context = holder.itemView.context
        val imageView = holder.binding.mangaPageImage
        holder.loadJob?.cancel()
        holder.loadJob = null
        holder.imageFile = null
        imageView.recycle()
        imageView.rotation = 0f
        val orientationInt = when (rotationDegrees.toInt()) {
            90 -> SubsamplingScaleImageView.ORIENTATION_90
            180 -> SubsamplingScaleImageView.ORIENTATION_180
            270 -> SubsamplingScaleImageView.ORIENTATION_270
            else -> SubsamplingScaleImageView.ORIENTATION_0
        }
        imageView.setOrientation(orientationInt)

        if (isPaged) {
            imageView.setMinimumScaleType(SubsamplingScaleImageView.SCALE_TYPE_CENTER_INSIDE)
        } else if (cropBorders) {
            imageView.setMinimumScaleType(SubsamplingScaleImageView.SCALE_TYPE_CENTER_CROP)
        } else if (fitToWidth) {
            imageView.setMinimumScaleType(SubsamplingScaleImageView.SCALE_TYPE_CUSTOM)
        } else {
            imageView.setMinimumScaleType(SubsamplingScaleImageView.SCALE_TYPE_CENTER_INSIDE)
        }

        imageView.contentDescription = "Page $pageNumber"
        imageView.visibility = View.VISIBLE
        holder.itemView.setPadding(
            if (horizontalPages) pageSpacingPx / 2 else 0,
            if (horizontalPages) 0 else pageSpacingPx / 2,
            if (horizontalPages) pageSpacingPx / 2 else 0,
            if (horizontalPages) 0 else pageSpacingPx / 2
        )
        holder.itemView.setOnClickListener { onPageTap() }
        imageView.setOnClickListener { onPageTap() }
        imageView.setOnLongClickListener {
            val file = holder.imageFile ?: return@setOnLongClickListener false
            if (!openImageOnLongPress) return@setOnLongClickListener false
            showImagePreviewDialog(context, file, pageNumber)
            true
        }
        holder.binding.mangaPageProgress.visibility = View.VISIBLE

        holder.loadJob = activity.lifecycleScope.launch {
            try {
                val pageFile = withContext(Dispatchers.IO) {
                    ReaderPageImageCache.get(context, image)
                }
                if (holder.bindVersion != bindVersion || holder.bindingAdapterPosition == RecyclerView.NO_POSITION) {
                    if (com.crimson.touch.BuildConfig.DEBUG) Log.d("ReaderPageImage", "Discard page $pageNumber; holder=${holder.bindingAdapterPosition}")
                    return@launch
                }

                holder.imageFile = pageFile.file
                val availableWidth = (holder.itemView.parent as? RecyclerView)?.width
                    ?.takeIf { it > 0 }
                    ?: context.resources.displayMetrics.widthPixels
                val availableHeight = (holder.itemView.parent as? RecyclerView)?.height
                    ?.takeIf { it > 0 }
                    ?: context.resources.displayMetrics.heightPixels
                val (effectiveWidth, effectiveHeight) = if (rotationDegrees.toInt() == 90 || rotationDegrees.toInt() == 270) {
                    pageFile.height to pageFile.width
                } else {
                    pageFile.width to pageFile.height
                }
                val pageHeight = if (isPaged) {
                    availableHeight
                } else if (cropBorders) {
                    val calculated = (availableWidth.toDouble() * effectiveHeight / effectiveWidth).toInt()
                    calculated.coerceAtLeast(availableHeight)
                } else {
                    (availableWidth.toDouble() * effectiveHeight / effectiveWidth)
                        .toInt()
                        .coerceAtLeast(1)
                }
                imageView.layoutParams = imageView.layoutParams.apply { height = pageHeight }
                imageView.setOnImageEventListener(
                    object : SubsamplingScaleImageView.DefaultOnImageEventListener() {
                        override fun onReady() {
                            if (holder.bindVersion != bindVersion || holder.bindingAdapterPosition == RecyclerView.NO_POSITION) return
                            if (com.crimson.touch.BuildConfig.DEBUG) Log.d("ReaderPageImage", "Ready page $pageNumber view=${imageView.width}x${imageView.height}")
                            imageView.visibility = View.VISIBLE
                            holder.binding.mangaPageProgress.visibility = View.GONE
                        }

                        override fun onImageLoadError(error: Exception) {
                            if (holder.bindVersion != bindVersion || holder.bindingAdapterPosition == RecyclerView.NO_POSITION) return
                            holder.binding.mangaPageProgress.visibility = View.GONE
                            if (com.crimson.touch.BuildConfig.DEBUG) {
                                Log.w("ReaderPageImage", "Tiled image decode failed for page $pageNumber", error)
                            }
                        }
                    }
                )
                if (com.crimson.touch.BuildConfig.DEBUG) {
                    Log.d("ReaderPageImage", "Render page $pageNumber holder=${holder.bindingAdapterPosition} view=${imageView.width}x${imageView.height} file=${pageFile.file.length()}")
                }
                imageView.visibility = View.VISIBLE
                imageView.setImage(ImageSource.uri(pageFile.file.absolutePath))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (holder.bindVersion != bindVersion || holder.bindingAdapterPosition == RecyclerView.NO_POSITION) return@launch
                holder.binding.mangaPageProgress.visibility = View.GONE
                if (com.crimson.touch.BuildConfig.DEBUG) {
                    Log.w("ReaderPageImage", "Page $pageNumber could not be loaded", error)
                }
            }
        }
    }

    private fun showImagePreviewDialog(context: Context, file: java.io.File, pageNumber: Int) {
        val dialog = Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val root = FrameLayout(context).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
        }

        val zoomView = SubsamplingScaleImageView(context).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
            setMinimumScaleType(SubsamplingScaleImageView.SCALE_TYPE_CENTER_INSIDE)
            setImage(ImageSource.uri(file.absolutePath))
        }
        root.addView(zoomView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val density = context.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val topBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(android.graphics.Color.parseColor("#CC121214"))
            setPadding(dp(16), dp(12), dp(16), dp(12))
            elevation = dp(8).toFloat()
        }

        val closeBtn = TextView(context).apply {
            text = "✕"
            textSize = 20f
            setTextColor(android.graphics.Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(16), dp(8))
            setOnClickListener { dialog.dismiss() }
        }
        topBar.addView(closeBtn)

        val titleText = TextView(context).apply {
            text = "Page $pageNumber"
            textSize = 16f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.WHITE)
        }
        topBar.addView(titleText, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val saveBtn = TextView(context).apply {
            text = "SAVE PAGE"
            textSize = 12f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.rgb(205, 210, 218))
            setBackgroundResource(com.crimson.touch.R.drawable.bg_pill_button)
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setOnClickListener {
                saveImageToGallery(context, file, pageNumber)
            }
        }
        topBar.addView(saveBtn)

        root.addView(topBar, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.TOP
        })

        dialog.setContentView(root)
        dialog.setOnDismissListener { zoomView.recycle() }
        dialog.show()
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    }

    private fun saveImageToGallery(context: Context, imageFile: java.io.File, pageNumber: Int) {
        try {
            val fileName = "Manga_Page_${pageNumber}_${System.currentTimeMillis()}.png"
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                val values = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "${android.os.Environment.DIRECTORY_PICTURES}/CrimsonTouch")
                    put(android.provider.MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { output ->
                        imageFile.inputStream().use { input -> input.copyTo(output) }
                    }
                    values.clear()
                    values.put(android.provider.MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    Toast.makeText(context, "Saved Page $pageNumber to Pictures/CrimsonTouch", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Failed to save image", Toast.LENGTH_SHORT).show()
                }
            } else {
                val targetDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_PICTURES)
                val crimsonDir = java.io.File(targetDir, "CrimsonTouch").apply { mkdirs() }
                val destFile = java.io.File(crimsonDir, fileName)
                imageFile.copyTo(destFile, overwrite = true)
                android.media.MediaScannerConnection.scanFile(context, arrayOf(destFile.absolutePath), arrayOf("image/png"), null)
                Toast.makeText(context, "Saved Page $pageNumber to Pictures/CrimsonTouch", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Log.e("BaseImageAdapter", "Error saving image", e)
            Toast.makeText(context, "Failed to save image: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onViewRecycled(holder: PageViewHolder) {
        holder.bindVersion++
        holder.loadJob?.cancel()
        holder.loadJob = null
        holder.imageFile = null
        holder.binding.mangaPageImage.recycle()
        holder.binding.mangaPageImage.setOnImageEventListener(null)
        holder.binding.mangaPageImage.visibility = View.INVISIBLE
        holder.binding.mangaPageProgress.visibility = View.GONE
        super.onViewRecycled(holder)
    }

    override fun getItemCount(): Int = images.size
}
