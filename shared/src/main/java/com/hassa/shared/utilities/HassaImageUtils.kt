package com.hassa.shared.utilities

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.hassa.shared.designsystem.LocalHassaColors
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object HassaImageEncoder {
  private const val DATA_URI_PREFIX = "data:image/jpeg;base64,"
  private const val MAX_DIMENSION_PX = 480
  private const val MAX_RAW_BYTES = 64 * 1024 // ~85K base64 chars, safely below Firestore 120K rule

  suspend fun encodeUriToDataUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
      val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, boundsOpts)
      }
      val origW = boundsOpts.outWidth
      val origH = boundsOpts.outHeight
      if (origW <= 0 || origH <= 0) return@runCatching null

      var sampleSize = 1
      val maxOrig = max(origW, origH)
      while (maxOrig / sampleSize > MAX_DIMENSION_PX * 2) {
        sampleSize *= 2
      }

      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
      } ?: return@runCatching null

      val maxCur = max(decoded.width, decoded.height)
      val scaled = if (maxCur > MAX_DIMENSION_PX) {
        val ratio = MAX_DIMENSION_PX.toFloat() / maxCur.toFloat()
        val targetW = (decoded.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (decoded.height * ratio).roundToInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
          if (it !== decoded) decoded.recycle()
        }
      } else {
        decoded
      }

      val baos = ByteArrayOutputStream()
      var quality = 78
      do {
        baos.reset()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        quality -= 12
      } while (baos.size() > MAX_RAW_BYTES && quality >= 30)

      val bytes = baos.toByteArray()
      scaled.recycle()

      if (bytes.isEmpty() || bytes.size > 88 * 1024) {
        null
      } else {
        DATA_URI_PREFIX + Base64.encodeToString(bytes, Base64.NO_WRAP)
      }
    }.getOrNull()
  }

  fun decodeDataUriBitmap(dataUri: String): Bitmap? {
    if (!dataUri.startsWith("data:image", ignoreCase = true)) return null
    val commaIdx = dataUri.indexOf(',')
    if (commaIdx <= 0 || commaIdx >= dataUri.lastIndex) return null
    return runCatching {
      val b64 = dataUri.substring(commaIdx + 1)
      val bytes = Base64.decode(b64, Base64.DEFAULT)
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
  }
}

@Composable
fun HassaAsyncOrDataImage(
  imageSource: String,
  contentDescription: String?,
  fallbackIcon: ImageVector,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Crop,
  placeholderTint: Color = LocalHassaColors.current.secondaryTextAccessible,
  placeholderBg: Color = LocalHassaColors.current.surfaceVariant,
) {
  val trimmed = imageSource.trim()
  val decodedBitmap = remember(trimmed) {
    if (trimmed.startsWith("data:image", ignoreCase = true)) {
      HassaImageEncoder.decodeDataUriBitmap(trimmed)?.asImageBitmap()
    } else {
      null
    }
  }

  when {
    decodedBitmap != null -> {
      Image(
        bitmap = decodedBitmap,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier,
      )
    }

    trimmed.startsWith("http://", ignoreCase = true) ||
      trimmed.startsWith("https://", ignoreCase = true) ||
      trimmed.startsWith("content://", ignoreCase = true) -> {
      AsyncImage(
        model = trimmed,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier,
      )
    }

    else -> {
      Box(
        modifier = modifier.background(placeholderBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = fallbackIcon,
          contentDescription = contentDescription,
          tint = placeholderTint,
          modifier = Modifier.fillMaxSize(0.45f).size(26.dp),
        )
      }
    }
  }
}
