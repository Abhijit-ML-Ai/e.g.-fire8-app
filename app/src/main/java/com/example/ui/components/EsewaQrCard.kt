package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.ByteArrayOutputStream
import kotlin.math.max

fun decodeQrBase64(base64: String): ImageBitmap? {
    if (base64.isBlank()) return null
    return try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

private const val MAX_QR_BASE64_CHARS = 340_000
private const val MAX_DUAL_PROOF_BASE64_CHARS = 450_000
private const val MAX_SINGLE_PROOF_BASE64_CHARS = 700_000

private fun preferredLossyFormat(): Bitmap.CompressFormat =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Bitmap.CompressFormat.WEBP_LOSSY
    } else {
        @Suppress("DEPRECATION")
        Bitmap.CompressFormat.WEBP
    }

private fun decodeSampledBitmap(context: Context, uri: Uri, maxDecodeDim: Int = 1920): Bitmap? {
    // Attempt 1: Classic BitmapFactory with safe two-pass inSampleSize.
    // Note: BitmapFactory.decodeStream(..., bounds) ALWAYS returns null when inJustDecodeBounds = true,
    // so only treat a null InputStream or non-positive outWidth/outHeight as failure.
    val factoryResult = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val streamOpened = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
            true
        } ?: false

        if (streamOpened && bounds.outWidth > 0 && bounds.outHeight > 0) {
            var sampleSize = 1
            while ((bounds.outWidth / sampleSize) > maxDecodeDim * 2 ||
                (bounds.outHeight / sampleSize) > maxDecodeDim * 2
            ) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } else {
            null
        }
    } catch (_: Throwable) {
        null
    }
    if (factoryResult != null) return factoryResult

    // Attempt 2: ImageDecoder on API 28+ (handles HEIC/HEIF, AVIF, EXIF rotation, and Photo Picker streams cleanly).
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val decoded = try {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            val bmp = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val longest = max(w, h)
                if (longest > maxDecodeDim) {
                    val scale = maxDecodeDim.toFloat() / longest.toFloat()
                    decoder.setTargetSize(
                        (w * scale).toInt().coerceAtLeast(1),
                        (h * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
            if (bmp.config == Bitmap.Config.HARDWARE) {
                val copy = bmp.copy(Bitmap.Config.ARGB_8888, false)
                bmp.recycle()
                copy
            } else {
                bmp
            }
        } catch (_: Throwable) {
            null
        }
        if (decoded != null) return decoded
    }

    // Attempt 3: Single-pass direct stream decode (covers one-shot provider streams).
    return try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
            BitmapFactory.decodeStream(stream, null, opts)
        }
    } catch (_: Throwable) {
        null
    }
}

private fun compressBitmapToBytes(bitmap: Bitmap, format: Bitmap.CompressFormat, quality: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val ok = try {
        bitmap.compress(format, quality, out)
    } catch (_: Throwable) {
        false
    }
    if (ok && out.size() > 0) return out.toByteArray()

    out.reset()
    return try {
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        out.toByteArray()
    } catch (_: Throwable) {
        ByteArray(0)
    }
}

private fun encodeBitmapWithLadder(
    raw: Bitmap,
    maxBase64Chars: Int,
    ladder: List<Pair<Int, Int>>,
    preferWebP: Boolean = true
): String? {
    val working = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && raw.config == Bitmap.Config.HARDWARE) {
            val copy = raw.copy(Bitmap.Config.ARGB_8888, false)
            raw.recycle()
            copy ?: return null
        } else {
            raw
        }
    } catch (_: Throwable) {
        if (!raw.isRecycled) raw.recycle()
        return null
    }

    try {
        val format = if (preferWebP) preferredLossyFormat() else Bitmap.CompressFormat.JPEG
        for ((maxDim, quality) in ladder) {
            val longest = max(working.width, working.height).coerceAtLeast(1)
            val scale = minOf(1f, maxDim.toFloat() / longest.toFloat())
            val targetW = (working.width * scale).toInt().coerceAtLeast(1)
            val targetH = (working.height * scale).toInt().coerceAtLeast(1)
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(working, targetW, targetH, true)
            } else {
                working
            }
            try {
                val bytes = compressBitmapToBytes(scaled, format, quality)
                if (bytes.isNotEmpty()) {
                    val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    if (encoded.length <= maxBase64Chars) return encoded
                }
            } finally {
                if (scaled !== working && !scaled.isRecycled) scaled.recycle()
            }
        }
        return null
    } catch (_: Throwable) {
        return null
    } finally {
        if (!working.isRecycled) working.recycle()
    }
}

/**
 * Sharp QR encoder (up to 800px WebP/JPEG, <= 340K Base64 chars) so eSewa QR codes scan cleanly.
 */
fun encodeUriToCompactQrBase64(context: Context, uri: Uri): String? {
    return try {
        val raw = decodeSampledBitmap(context, uri, maxDecodeDim = 1280) ?: return null
        encodeBitmapWithLadder(
            raw = raw,
            maxBase64Chars = MAX_QR_BASE64_CHARS,
            ladder = listOf(
                800 to 90,
                800 to 82,
                720 to 76,
                640 to 70,
                540 to 62,
                480 to 52
            ),
            preferWebP = true
        )
    } catch (_: Throwable) {
        null
    }
}

/**
 * HD encoder for dual match screenshots (Victory + History proof stored together in one doc).
 * Starts at 1440px HD WebP and steps down only as needed to stay <= 450K Base64 chars each
 * (~900KB combined, safely within Firestore's 1 MiB document limit).
 */
fun encodeScreenshotUriToBase64(context: Context, uri: Uri): String? {
    return try {
        val raw = decodeSampledBitmap(context, uri, maxDecodeDim = 1920) ?: return null
        encodeBitmapWithLadder(
            raw = raw,
            maxBase64Chars = MAX_DUAL_PROOF_BASE64_CHARS,
            ladder = listOf(
                1440 to 86,
                1280 to 82,
                1280 to 74,
                1152 to 68,
                1080 to 64,
                960 to 58,
                840 to 52,
                720 to 48,
                640 to 44,
                540 to 40
            ),
            preferWebP = true
        )
    } catch (_: Throwable) {
        null
    }
}

/**
 * Full-HD encoder for single-image proof documents (eSewa Deposit proofs & Dispute tickets).
 * Starts at 1600px HD WebP and steps down cleanly to stay <= 700K Base64 chars so text, IDs,
 * and transaction numbers remain crystal clear when zoomed in by Staff/Admin.
 */
fun encodeSingleProofHdBase64(context: Context, uri: Uri): String? {
    return try {
        val raw = decodeSampledBitmap(context, uri, maxDecodeDim = 2048) ?: return null
        encodeBitmapWithLadder(
            raw = raw,
            maxBase64Chars = MAX_SINGLE_PROOF_BASE64_CHARS,
            ladder = listOf(
                1600 to 88,
                1440 to 84,
                1280 to 80,
                1280 to 72,
                1080 to 68,
                960 to 62,
                840 to 56,
                720 to 52,
                640 to 46,
                540 to 40
            ),
            preferWebP = true
        )
    } catch (_: Throwable) {
        null
    }
}

@Composable
fun EsewaQrCard(
    esewaId: String,
    esewaName: String,
    qrBase64: String,
    modifier: Modifier = Modifier
) {
    val decodedBitmap = remember(qrBase64) { decodeQrBase64(qrBase64) }

    Surface(
        color = CarbonSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.QrCode2, contentDescription = "eSewa QR", tint = EmeraldWin, modifier = Modifier.size(20.dp))
                Text(
                    text = "eSewa Wallet QR",
                    style = MaterialTheme.typography.titleSmall,
                    color = EmeraldWin,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                color = Color.White,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(196.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (decodedBitmap != null) {
                        Image(
                            bitmap = decodedBitmap,
                            contentDescription = "Admin eSewa QR Code",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        DeterministicQrFallback(seed = "$esewaId|$esewaName")
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = esewaName,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "eSewa ID: $esewaId",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldWin
                )
                if (decodedBitmap == null) {
                    Text(
                        text = "Admin has not uploaded a custom QR image yet; pay via eSewa ID above or wait for QR upload.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                } else {
                    Text(
                        text = "Scan QR with eSewa App and enter your Transaction Ref below",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BankQrCard(
    bankName: String,
    accountName: String,
    accountNumber: String,
    qrBase64: String,
    modifier: Modifier = Modifier
) {
    val decodedBitmap = remember(qrBase64) { decodeQrBase64(qrBase64) }

    Surface(
        color = CarbonSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, com.example.ui.theme.SolarGold.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Default.QrCode2,
                    contentDescription = "Bank QR",
                    tint = com.example.ui.theme.SolarGold,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Bank Transfer QR (Deposit Only)",
                    style = MaterialTheme.typography.titleSmall,
                    color = com.example.ui.theme.SolarGold,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                color = Color.White,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(196.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (decodedBitmap != null) {
                        Image(
                            bitmap = decodedBitmap,
                            contentDescription = "Admin Bank QR Code",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        DeterministicQrFallback(seed = "$bankName|$accountNumber|$accountName")
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (accountName.isNotBlank()) {
                    Text(
                        text = accountName,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (bankName.isNotBlank() || accountNumber.isNotBlank()) {
                    Text(
                        text = listOf(bankName, accountNumber).filter { it.isNotBlank() }.joinToString(" • "),
                        style = MaterialTheme.typography.labelMedium,
                        color = com.example.ui.theme.SolarGold
                    )
                }
                Text(
                    text = if (decodedBitmap != null) {
                        "Scan QR with Mobile Banking / Fonepay & enter Reference ID below"
                    } else {
                        "No custom Bank QR uploaded yet; transfer using bank details above."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (decodedBitmap != null) TextSecondary else TextMuted,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun DeterministicQrFallback(seed: String) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val grid = 21
        val cell = size.width / grid
        var hash = seed.hashCode().toLong() and 0xFFFFFFFFL

        fun drawFinder(startCol: Int, startRow: Int) {
            for (r in 0 until 7) {
                for (c in 0 until 7) {
                    val border = r == 0 || r == 6 || c == 0 || c == 6
                    val inner = r in 2..4 && c in 2..4
                    if (border || inner) {
                        drawRect(
                            color = Color(0xFF0E141B),
                            topLeft = Offset((startCol + c) * cell, (startRow + r) * cell),
                            size = Size(cell + 0.5f, cell + 0.5f)
                        )
                    }
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(grid - 7, 0)
        drawFinder(0, grid - 7)

        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val inTopLeft = r < 8 && c < 8
                val inTopRight = r < 8 && c >= grid - 8
                val inBottomLeft = r >= grid - 8 && c < 8
                if (inTopLeft || inTopRight || inBottomLeft) continue

                hash = (hash * 1664525L + 1013904223L) and 0xFFFFFFFFL
                if ((hash % 3L) == 0L) {
                    drawRect(
                        color = Color(0xFF0E141B),
                        topLeft = Offset(c * cell, r * cell),
                        size = Size(cell + 0.5f, cell + 0.5f)
                    )
                }
            }
        }
    }
}
