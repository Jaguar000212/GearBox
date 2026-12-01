package com.jaguar.gearbox.ui.tools

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.jaguar.gearbox.R
import com.jaguar.gearbox.data.Tools
import com.jaguar.gearbox.images.ImageStudioCrop
import com.jaguar.gearbox.images.ImageStudioEdit
import com.jaguar.gearbox.images.ImageStudioExport
import com.jaguar.gearbox.images.ImageStudioFormat
import com.jaguar.gearbox.images.ImageStudioImage
import com.jaguar.gearbox.images.ImageStudioLimits
import com.jaguar.gearbox.images.StudioCollageLayout
import com.jaguar.gearbox.images.StudioEnhancement
import com.jaguar.gearbox.images.StudioImageFit
import com.jaguar.gearbox.images.StudioReplacementGate
import com.jaguar.gearbox.images.StudioReplacementRequest
import com.jaguar.gearbox.images.collageStudioImages
import com.jaguar.gearbox.images.exportStudioImage
import com.jaguar.gearbox.images.loadStudioImage
import com.jaguar.gearbox.images.loadStudioReplacement
import com.jaguar.gearbox.images.studioCollageCells
import com.jaguar.gearbox.images.transformStudioImage
import com.jaguar.gearbox.ui.components.AdaptiveToolLayout
import com.jaguar.gearbox.ui.components.CompactChoiceSelector
import com.jaguar.gearbox.ui.components.ToolReferenceFooter
import com.jaguar.gearbox.ui.components.ToolScaffold
import com.jaguar.gearbox.ui.components.rememberImageStudioModes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class StudioOutput(
    val image: Bitmap,
    val encoded: ImageStudioExport,
    val format: ImageStudioFormat,
    val generation: Long
)

private data class StudioReview(val output: StudioOutput, val share: Boolean)

private fun studioFormatLabel(format: ImageStudioFormat): Int = when (format) {
    ImageStudioFormat.PNG -> R.string.studio_png
    ImageStudioFormat.JPEG -> R.string.studio_jpeg
    ImageStudioFormat.WEBP -> R.string.studio_webp
}

/** initialImage is an internal test seam; normal navigation always starts without an image. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImageStudioScreen(
    onNavigateBack: () -> Unit,
    initialImage: ImageStudioImage? = null,
    initialCollage: List<ImageStudioImage> = emptyList(),
    replacementLoader: (suspend (android.net.Uri, Long) -> ImageStudioImage)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var active by remember { mutableStateOf(true) }
    var generation by remember { mutableLongStateOf(0) }
    var collageMode by remember { mutableStateOf(initialCollage.isNotEmpty()) }
    var collageImages by remember { mutableStateOf(initialCollage) }
    var collageWidth by remember { mutableStateOf("1024") }
    var collageHeight by remember { mutableStateOf("1024") }
    var collageLayout by remember { mutableStateOf(StudioCollageLayout.GRID) }
    var collageFit by remember { mutableStateOf(StudioImageFit.CONTAIN) }
    var background by remember { mutableStateOf("#FFFFFF") }
    var brightness by remember { mutableStateOf("0") }
    var contrast by remember { mutableStateOf("0") }
    var saturation by remember { mutableStateOf("0") }
    var source by remember { mutableStateOf(initialImage) }
    var edits by remember { mutableStateOf<List<ImageStudioEdit>>(emptyList()) }
    var output by remember { mutableStateOf<StudioOutput?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    var busy by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    val replacements = remember { StudioReplacementGate() }
    var singleRequest by remember { mutableStateOf<StudioReplacementRequest?>(null) }
    var collageRequest by remember { mutableStateOf<StudioReplacementRequest?>(null) }
    var replacementJob by remember { mutableStateOf<Job?>(null) }
    var loadingReplacement by remember { mutableStateOf(false) }
    var review by remember { mutableStateOf<StudioReview?>(null) }
    var pendingSave by remember { mutableStateOf<StudioOutput?>(null) }
    var message by remember { mutableStateOf<Int?>(null) }
    var left by remember { mutableStateOf("0") }
    var top by remember { mutableStateOf("0") }
    var right by remember { mutableStateOf(initialImage?.bitmap?.width?.toString().orEmpty()) }
    var bottom by remember { mutableStateOf(initialImage?.bitmap?.height?.toString().orEmpty()) }
    var width by remember { mutableStateOf(initialImage?.bitmap?.width?.toString().orEmpty()) }
    var height by remember { mutableStateOf(initialImage?.bitmap?.height?.toString().orEmpty()) }
    var format by remember { mutableStateOf(ImageStudioFormat.PNG) }
    var quality by remember { mutableStateOf("90") }
    var aspectLock by remember { mutableStateOf(true) }
    fun cancelReplacement() {
        replacements.cancel(); replacementJob?.cancel(); replacementJob = null; loadingReplacement =
            false
    }

    fun invalidate() {
        cancelReplacement()
        generation++; job?.cancel(); job = null; busy = false
        output = null; review = null; pendingSave = null; message = null
    }

    fun install(image: ImageStudioImage, imageWidth: String, imageHeight: String) {
        edits = emptyList(); source = image; left = "0"; top = "0"; right = imageWidth; bottom =
            imageHeight
        width = imageWidth; height = imageHeight
    }
    rememberImageStudioModes(
        mapOf(
            "format" to if (format == ImageStudioFormat.WEBP) "WEBP_LOSSY" else format.name,
            "quality" to quality, "aspectLock" to aspectLock.toString()
        ), onRestoreMode = { saved ->
            // A late preference read must not cancel a pick, transform or export already requested.
            if (generation == 0L && !picking && !loadingReplacement) {
                format =
                    if (saved["format"] == "WEBP_LOSSY") ImageStudioFormat.WEBP else ImageStudioFormat.valueOf(
                        saved.getValue("format")
                    )
                quality = saved.getValue("quality"); aspectLock =
                    saved.getValue("aspectLock").toBooleanStrict()
            }
        })
    fun receiveReplacement(
        request: StudioReplacementRequest?,
        uris: List<android.net.Uri>,
        collage: Boolean
    ) {
        if (request == null) return
        // The launcher owns this request until its one result returns. A canceled request cannot
        // borrow a later editor session or become valid again after switching modes.
        picking = false
        if (!active || !replacements.current(
                request,
                generation,
                collageMode
            ) || request.collage != collage
        ) return
        if (uris.isEmpty()) {
            replacements.finish(request); return
        }
        if (uris.size !in (if (collage) 2..4 else 1..1)) {
            replacements.finish(request); message = R.string.studio_collage_invalid; return
        }
        loadingReplacement = true
        replacementJob = scope.launch {
            var replacement: List<ImageStudioImage>? = null
            var installed = false
            try {
                replacement = loadStudioReplacement(
                    uris,
                    if (collage) 1_000_000L else ImageStudioLimits.MAX_PIXELS
                ) { uri, limit ->
                    replacementLoader?.invoke(uri, limit)
                        ?: loadStudioImage(context.contentResolver, uri, limit)
                }
                val candidates = requireNotNull(replacement)
                require(candidates.size == uris.size && candidates.all {
                    !it.bitmap.isRecycled && ImageStudioLimits.validOutput(
                        it.bitmap.width,
                        it.bitmap.height
                    )
                })
                val single = if (collage) null else candidates.single()
                val imageWidth = single?.bitmap?.width?.toString().orEmpty()
                val imageHeight = single?.bitmap?.height?.toString().orEmpty()
                if (active && replacements.current(request, generation, collageMode)) {
                    // Main-thread state changes without suspension: old state survives until every
                    // replacement image is decoded. Never recycle old visible/worker-owned bitmaps.
                    // Ownership transfers before publication; even a catastrophic state-write failure
                    // must never make finally recycle a bitmap that the UI may already reference.
                    installed = true
                    generation++; job?.cancel(); job = null; busy = false
                    output = null; review = null; pendingSave = null; message = null
                    if (collage) collageImages = candidates else if (single != null) install(
                        single,
                        imageWidth,
                        imageHeight
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (active && replacements.current(request, generation, collageMode)) message =
                    R.string.studio_failed
            } catch (_: OutOfMemoryError) {
                if (active && replacements.current(request, generation, collageMode)) message =
                    R.string.studio_failed
            } finally {
                if (!installed) replacement?.forEach { if (!it.bitmap.isRecycled) it.bitmap.recycle() }
                if (replacements.finish(request)) {
                    loadingReplacement = false; replacementJob = null
                }
            }
        }
    }

    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            val request = singleRequest; singleRequest = null
            receiveReplacement(request, listOfNotNull(uri), false)
        }
    val collagePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(4)) { uris ->
            val request = collageRequest; collageRequest = null
            receiveReplacement(request, uris, true)
        }
    val saveLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { response ->
            val snapshot = pendingSave; pendingSave = null
            val uri = response.data?.data
            if (response.resultCode == Activity.RESULT_OK && uri != null) {
                if (!active || snapshot == null || output !== snapshot || snapshot.generation != generation) {
                    if (active) message = R.string.studio_stale
                } else {
                    saving = true
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) {
                                snapshot.encoded.file.inputStream().use { input ->
                                    (context.contentResolver.openOutputStream(uri, "w")
                                        ?: error("No destination stream")).use { destination ->
                                        val buffer = ByteArray(8192)
                                        while (true) {
                                            coroutineContext.ensureActive()
                                            val count = input.read(buffer)
                                            if (count < 0) break
                                            destination.write(buffer, 0, count)
                                        }
                                    }
                                }
                            }
                            if (active && output === snapshot && generation == snapshot.generation) message =
                                R.string.studio_saved
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            if (active) message = R.string.studio_failed
                        } finally {
                            if (active) saving = false
                        }
                    }
                }
            }
        }
    DisposableEffect(Unit) {
        onDispose {
            active = false; cancelReplacement(); generation++; job?.cancel(); pendingSave =
            null; review = null
        }
    }
    fun parsedUnsigned(text: String): Int? =
        text.takeIf { Regex("0|[1-9][0-9]{0,4}").matches(it) }?.toIntOrNull()

    val crop = listOf(left, top, right, bottom).map(::parsedUnsigned).let { values ->
        if (values.all { it != null }) ImageStudioCrop(
            values[0]!!,
            values[1]!!,
            values[2]!!,
            values[3]!!
        ) else null
    }
    val enhancement = listOf(brightness, contrast, saturation).map {
        it.toIntOrNull()?.takeIf { n -> n in -100..100 }
    }.let {
        if (it.all { value -> value != null }) StudioEnhancement(
            it[0]!!,
            it[1]!!,
            it[2]!!
        ) else null
    }
    val backgroundColor =
        background.takeIf { Regex("#[0-9a-fA-F]{6}").matches(it) }?.drop(1)?.toLongOrNull(16)
            ?.or(0xff000000L)?.toInt()
    val targetWidth = parsedUnsigned(if (collageMode) collageWidth else width)
    val cropValid = source?.let { crop?.validFor(it.bitmap.width, it.bitmap.height) } == true
    val targetHeight =
        if (!collageMode && aspectLock && cropValid && targetWidth != null && crop != null) {
            val numerator = targetWidth.toLong() * (crop.bottom - crop.top)
            ((numerator * 2 + (crop.right - crop.left)) / (2L * (crop.right - crop.left))).takeIf { it <= Int.MAX_VALUE }
                ?.toInt()
        } else if (collageMode || !aspectLock) parsedUnsigned(if (collageMode) collageHeight else height) else null
    val qualityValue =
        if (format == ImageStudioFormat.PNG) 90 else parsedUnsigned(quality)?.takeIf { it in 1..100 }
    val collageSizeValid = targetWidth != null && targetHeight != null &&
            runCatching {
                studioCollageCells(
                    collageImages.size,
                    targetWidth,
                    targetHeight,
                    collageLayout
                )
            }.isSuccess
    val canGenerate =
        (if (collageMode) collageImages.size in 2..4 && backgroundColor != null && collageSizeValid else source != null && cropValid) && targetWidth != null && targetHeight != null &&
                ImageStudioLimits.validOutput(
                    targetWidth,
                    targetHeight
                ) && qualityValue != null && enhancement != null && !busy && !saving && !picking && !loadingReplacement
    ToolScaffold(
        stringResource(R.string.studio_title),
        Tools.byRoute(Tools.ROUTE_IMAGE_STUDIO)!!.icon,
        onNavigateBack
    ) {
        CompactChoiceSelector(
            stringResource(R.string.studio_mode), collageMode, listOf(false, true),
            { context.getString(if (it) R.string.studio_collage else R.string.studio_single) },
            {
                if (!saving && !picking && collageMode != it) {
                    invalidate(); collageMode = it

                }
            })
        val hasSource = if (collageMode) collageImages.isNotEmpty() else source != null
        val chooseLabel = stringResource(if (collageMode) R.string.studio_choose_collage else R.string.studio_choose)
        val chooseImage: () -> Unit = {
            if (collageMode) {
                collageRequest = replacements.begin(generation, true)
                picking = true
                message = null
                runCatching { collagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    .onFailure {
                        picking = false
                        cancelReplacement()
                        singleRequest = null
                        collageRequest = null
                        message = R.string.studio_failed
                    }
            } else {
                singleRequest = replacements.begin(generation, false)
                picking = true
                message = null
                runCatching { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    .onFailure {
                        picking = false
                        cancelReplacement()
                        singleRequest = null
                        collageRequest = null
                        message = R.string.studio_failed
                    }
            }
        }
        val canChooseImage = !saving && !picking && !loadingReplacement
        if (hasSource) OutlinedButton(onClick = chooseImage, enabled = canChooseImage) {
            Text(chooseLabel)
        } else Card(Modifier.fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Tools.byRoute(Tools.ROUTE_IMAGE_STUDIO)!!.icon, contentDescription = null,
                    modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.studio_start_heading), style = MaterialTheme.typography.titleMedium)
                Button(onClick = chooseImage, enabled = canChooseImage) { Text(chooseLabel) }
            }
        }

        (if (collageMode) collageImages.firstOrNull() else source)?.let { image ->
            AdaptiveToolLayout(input = {
                if (collageMode) {
                    Text(stringResource(R.string.studio_collage_count, collageImages.size))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        collageImages.forEachIndexed { index, item ->
                            Image(
                                item.bitmap.asImageBitmap(),
                                stringResource(R.string.studio_collage_preview, index + 1),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(92.dp)
                            )
                        }
                    }
                    StudioCollageChoices(
                        collageLayout,
                        collageFit,
                        background,
                        !saving,
                        { collageLayout = it; invalidate() },
                        { collageFit = it; invalidate() },
                        { background = it; invalidate() })
                    Text(
                        stringResource(R.string.studio_collage_note),
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Text(
                        stringResource(
                            R.string.studio_source,
                            image.bitmap.width,
                            image.bitmap.height,
                            image.originalWidth,
                            image.originalHeight
                        )
                    )
                    Image(
                        image.bitmap.asImageBitmap(),
                        stringResource(R.string.studio_source_preview),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                    )
                    // A cancelled picker keeps the same bitmap, while a committed swap resets source-bound draft fields.
                    androidx.compose.runtime.key(image.bitmap) {
                        ImageStudioMarkup(
                            image.bitmap.width,
                            image.bitmap.height,
                            edits,
                            !saving,
                            onDraftChanged = { invalidate() },
                            onEditsChanged = { edits = it; invalidate() })
                    }
                    StudioNumber(left, { left = it; invalidate() }, R.string.studio_left, !saving)
                    StudioNumber(top, { top = it; invalidate() }, R.string.studio_top, !saving)
                    StudioNumber(
                        right,
                        { right = it; invalidate() },
                        R.string.studio_right,
                        !saving
                    )
                    StudioNumber(
                        bottom,
                        { bottom = it; invalidate() },
                        R.string.studio_bottom,
                        !saving
                    )
                    Text(
                        stringResource(R.string.studio_crop_note),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                StudioNumber(
                    if (collageMode) collageWidth else width,
                    { if (collageMode) collageWidth = it else width = it; invalidate() },
                    R.string.studio_width,
                    !saving
                )
                StudioNumber(
                    if (!collageMode && aspectLock) targetHeight?.toString()
                        .orEmpty() else if (collageMode) collageHeight else height,
                    { if (collageMode) collageHeight = it else height = it; invalidate() },
                    R.string.studio_height,
                    !saving && (collageMode || !aspectLock)
                )
                if (!collageMode) Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.studio_lock), modifier = Modifier.weight(1f))
                    val lockLabel = stringResource(R.string.studio_lock)
                    Switch(
                        checked = aspectLock,
                        enabled = !saving,
                        modifier = Modifier.semantics { contentDescription = lockLabel },
                        onCheckedChange = {
                            if (!it && targetHeight != null) height = targetHeight.toString()
                            aspectLock = it; invalidate()
                        })
                }
                if (!collageMode) Text(
                    stringResource(R.string.studio_lock_note),
                    style = MaterialTheme.typography.bodySmall
                )
                StudioEnhancementControls(
                    brightness,
                    contrast,
                    saturation,
                    !saving,
                    { brightness = it; invalidate() },
                    { contrast = it; invalidate() },
                    { saturation = it; invalidate() })
                CompactChoiceSelector(
                    stringResource(R.string.studio_format),
                    format,
                    ImageStudioFormat.entries,
                    { context.getString(studioFormatLabel(it)) },
                    {
                        if (!saving) {
                            format = it; invalidate()
                        }
                    })
                if (format != ImageStudioFormat.PNG) StudioNumber(
                    quality,
                    { quality = it; invalidate() },
                    R.string.studio_quality,
                    !saving
                )
                if (!canGenerate && !busy && !saving) Text(
                    stringResource(if (collageMode) R.string.studio_collage_invalid else R.string.studio_invalid),
                    color = MaterialTheme.colorScheme.error
                )
                Button(
                    enabled = canGenerate,
                    onClick = {
                        val selectedCrop = crop
                        val selectedEnhancement = enhancement ?: return@Button
                        val selectedCollage = collageMode;
                        val selectedSources = collageImages.map { it.bitmap }
                        val selectedLayout = collageLayout;
                        val selectedFit = collageFit;
                        val selectedBackground = backgroundColor
                        val w = targetWidth ?: return@Button;
                        val h = targetHeight ?: return@Button;
                        val q = qualityValue ?: return@Button
                        invalidate();
                        val token = generation;
                        val selectedFormat = format;
                        val selectedEdits = edits.toList()
                        busy = true
                        job = scope.launch {
                            var transformed: Bitmap? = null
                            var preview: Bitmap? = null
                            try {
                                transformed = if (selectedCollage) collageStudioImages(
                                    selectedSources, w, h, selectedLayout, selectedFit,
                                    requireNotNull(selectedBackground), selectedEnhancement
                                )
                                else transformStudioImage(
                                    image.bitmap,
                                    requireNotNull(selectedCrop),
                                    w,
                                    h,
                                    selectedEdits,
                                    selectedEnhancement
                                )
                                val encoded = exportStudioImage(
                                    context.cacheDir,
                                    requireNotNull(transformed),
                                    selectedFormat,
                                    q
                                )
                                // Keep ownership before crossing the cancellation boundary back to Main.
                                withContext(Dispatchers.IO) {
                                    preview = BitmapFactory.decodeFile(encoded.file.absolutePath)
                                        ?: error("No encoded preview")
                                }
                                if (active && generation == token) {
                                    output = StudioOutput(
                                        requireNotNull(preview),
                                        encoded,
                                        selectedFormat,
                                        token
                                    ); preview = null
                                }
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                if (active && token == generation) message = R.string.studio_failed
                            } catch (_: OutOfMemoryError) {
                                if (active && token == generation) message = R.string.studio_failed
                            } finally {
                                transformed?.recycle(); preview?.recycle(); if (active && token == generation) busy =
                                    false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.studio_generate)) }
                if (busy || loadingReplacement) TextButton(onClick = { if (loadingReplacement) cancelReplacement() else invalidate() }) {
                    Text(
                        stringResource(R.string.studio_cancel_work)
                    )
                }
                TextButton(
                    enabled = !saving,
                    onClick = {
                        invalidate(); if (collageMode) collageImages = emptyList() else {
                        edits = emptyList(); source = null
                    }
                    }) { Text(stringResource(R.string.studio_remove)) }
            }, result = {
                output?.let { generated ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(
                            Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(stringResource(R.string.studio_output_heading), style = MaterialTheme.typography.titleMedium)
                            Image(
                                generated.image.asImageBitmap(),
                                stringResource(R.string.studio_output_preview),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp)
                            )
                            Text(
                                stringResource(
                                    R.string.studio_review_info,
                                    generated.image.width,
                                    generated.image.height,
                                    context.getString(studioFormatLabel(generated.format)),
                                    generated.encoded.file.length()
                                )
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    enabled = !saving && !picking && !loadingReplacement && pendingSave == null,
                                    onClick = { review = StudioReview(generated, false) }
                                ) { Text(stringResource(R.string.studio_save)) }
                                OutlinedButton(
                                    enabled = !saving && !picking && !loadingReplacement && pendingSave == null,
                                    onClick = { review = StudioReview(generated, true) }
                                ) { Text(stringResource(R.string.studio_share)) }
                            }
                        }
                    }
                }
            })
        }
        if ((busy || loadingReplacement) && (if (collageMode) collageImages.isEmpty() else source == null)) TextButton(
            onClick = { if (loadingReplacement) cancelReplacement() else invalidate() }) {
            Text(
                stringResource(R.string.studio_cancel_work)
            )
        }
        if (loadingReplacement) Text(stringResource(R.string.studio_replacement_loading))
        if (busy || saving || loadingReplacement) {
            LinearProgressIndicator(Modifier.fillMaxWidth()); Text(stringResource(R.string.studio_busy))
        }
        message?.let { Text(stringResource(it)) }
        ToolReferenceFooter(
            R.string.studio_disclosure,
            R.string.studio_encoding,
            R.string.studio_lifetime
        )
    }
    review?.let { request ->
        val snapshot = request.output
        AlertDialog(
            onDismissRequest = { review = null },
            title = { Text(stringResource(if (request.share) R.string.studio_review_share else R.string.studio_review_save)) },
            text = {
                Column {
                    Image(
                        snapshot.image.asImageBitmap(),
                        stringResource(R.string.studio_output_preview),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                    )
                    Text(
                        stringResource(
                            R.string.studio_review_info,
                            snapshot.image.width,
                            snapshot.image.height,
                            context.getString(studioFormatLabel(snapshot.format)),
                            snapshot.encoded.file.length()
                        )
                    )
                    Text(stringResource(if (request.share) R.string.studio_share_note else R.string.studio_save_note))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val current =
                        active && review === request && output === snapshot && generation == snapshot.generation && !saving && !picking && !loadingReplacement
                    review = null
                    if (current) {
                        if (request.share) runCatching {
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                snapshot.encoded.file
                            )
                            val send = Intent(Intent.ACTION_SEND).setType(snapshot.encoded.mimeType)
                                .putExtra(Intent.EXTRA_STREAM, uri)
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                .apply { clipData = ClipData.newRawUri("Image", uri) }
                            context.startActivity(
                                Intent.createChooser(
                                    send,
                                    context.getString(R.string.studio_share)
                                )
                            )
                        }.onFailure { message = R.string.studio_failed }
                        else {
                            pendingSave = snapshot
                            runCatching {
                                saveLauncher.launch(
                                    Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                                        .setType(snapshot.encoded.mimeType).putExtra(
                                            Intent.EXTRA_TITLE,
                                            "GearBox-image-${System.currentTimeMillis()}.${snapshot.format.extension}"
                                        )
                                )
                            }
                                .onFailure { pendingSave = null; message = R.string.studio_failed }
                        }
                    }
                }) { Text(stringResource(if (request.share) R.string.studio_continue_share else R.string.studio_continue_save)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    review = null
                }) { Text(stringResource(R.string.studio_cancel)) }
            })
    }
}

@Composable
private fun StudioNumber(value: String, onChange: (String) -> Unit, label: Int, enabled: Boolean) {
    OutlinedTextField(
        value,
        onChange,
        label = { Text(stringResource(label)) },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )
}
