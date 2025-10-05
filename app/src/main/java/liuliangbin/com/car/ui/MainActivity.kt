package liuliangbin.com.car.ui

import android.Manifest
import android.app.Activity
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.luck.picture.lib.basic.PictureSelector
import com.luck.picture.lib.config.SelectMimeType
import com.luck.picture.lib.entity.LocalMedia
import com.luck.picture.lib.interfaces.OnResultCallbackListener
import com.luck.picture.lib.style.BottomNavBarStyle
import com.luck.picture.lib.style.PictureSelectorStyle
import com.luck.picture.lib.style.TitleBarStyle
import liuliangbin.com.car.ocr.OcrService
import liuliangbin.com.car.util.CoilEngine
import java.io.File
import kotlin.math.roundToInt

// 定义自定义颜色 (根据设计稿更新)
val PrimaryColor = Color(0xFF10B981) // 主色调
val BackgroundDark = Color(0xFF0D1117) // 深色背景
val SurfaceDark = Color(0xFF161B22) // 深色表面/卡片背景
val TextDark = Color(0xFFE5E7EB) // 深色文本
val SubtextDark = Color(0xFF9CA3AF) // 深色次要文本
val BorderDark = Color(0xFF30363D) // 深色边框

/**
 * 定义用于存储提交信息的数据类
 * @param id 唯一标识符(自增)
 * @param plateNumber 车牌号
 * @param productName 产品名称
 * @param carFrontUri 车头照片URI
 * @param invoiceUris 发货单照片URI列表
 * @param driverCabinUri 驾驶室照片URI
 * @param carRearUri 车尾照片URI
 * @param timestamp 提交时的时间戳(毫秒)
 * @param createTime 创建时间(可读格式: 2025-10-01 17:05:23)
 */
data class Submission(
    val id: Int,
    val createTime: String = "",
    val plateNumber: String,
    val productName: String,
    val carFrontUri: String?,
    val invoiceUris: List<String>,
    val driverCabinUri: String?,
    val carRearUri: String?,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * 数据持久化工具对象
 */
object DataManager {
    private const val FILENAME = "submissions.json"

    /**
     * 格式化时间戳为可读格式
     * @param timestamp 时间戳(毫秒)
     * @return 格式化后的时间字符串 (例: 2025-10-01 17:05:23)
     */
    private fun formatTimestamp(timestamp: Long): String {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
        return sdf.format(java.util.Date(timestamp))
    }

    /**
     * 保存提交记录
     * @param context 上下文
     * @param plateNumber 车牌号
     * @param productName 产品名称
     * @param carFrontUri 车头照片URI
     * @param invoiceUris 发货单照片URI列表
     * @param driverCabinUri 驾驶室照片URI
     * @param carRearUri 车尾照片URI
     */
    fun saveSubmission(
        context: Context,
        plateNumber: String,
        productName: String,
        carFrontUri: String?,
        invoiceUris: List<String>,
        driverCabinUri: String?,
        carRearUri: String?
    ) {
        val file = File(context.filesDir, FILENAME)

        // 读取现有数据
        val submissions = readSubmissions(context).toMutableList()

        // 生成新ID (最大ID + 1)
        val newId = if (submissions.isEmpty()) 1 else (submissions.maxOf { it.id } + 1)

        // 创建新记录
        val timestamp = System.currentTimeMillis()
        val newSubmission = Submission(
            id = newId,
            createTime = formatTimestamp(timestamp),
            plateNumber = plateNumber,
            productName = productName,
            carFrontUri = carFrontUri,
            invoiceUris = invoiceUris,
            driverCabinUri = driverCabinUri,
            carRearUri = carRearUri,
            timestamp = timestamp
        )

        // 添加新记录
        submissions.add(newSubmission)

        // 手动构建JSON以保持字段顺序
        val jsonBuilder = StringBuilder()
        jsonBuilder.append("{\n  \"submissions\": [\n")
        submissions.forEachIndexed { index, submission ->
            jsonBuilder.append("    {\n")
            jsonBuilder.append("      \"id\": ${submission.id},\n")
            jsonBuilder.append("      \"createTime\": \"${submission.createTime}\",\n")
            jsonBuilder.append("      \"plateNumber\": \"${submission.plateNumber}\",\n")
            jsonBuilder.append("      \"productName\": \"${submission.productName}\",\n")
            jsonBuilder.append("      \"carFrontUri\": ${if (submission.carFrontUri != null) "\"${submission.carFrontUri}\"" else "null"},\n")
            jsonBuilder.append("      \"invoiceUris\": [\n")
            submission.invoiceUris.forEachIndexed { uriIndex, uri ->
                jsonBuilder.append("        \"$uri\"")
                if (uriIndex < submission.invoiceUris.size - 1) jsonBuilder.append(",")
                jsonBuilder.append("\n")
            }
            jsonBuilder.append("      ],\n")
            jsonBuilder.append("      \"driverCabinUri\": ${if (submission.driverCabinUri != null) "\"${submission.driverCabinUri}\"" else "null"},\n")
            jsonBuilder.append("      \"carRearUri\": ${if (submission.carRearUri != null) "\"${submission.carRearUri}\"" else "null"},\n")
            jsonBuilder.append("      \"timestamp\": ${submission.timestamp}\n")
            jsonBuilder.append("    }")
            if (index < submissions.size - 1) jsonBuilder.append(",")
            jsonBuilder.append("\n")
        }
        jsonBuilder.append("  ]\n}")

        file.writeText(jsonBuilder.toString())
        Log.d("DataManager", "Submission saved: ID=$newId, File=$file")
    }

    /**
     * 读取所有提交记录
     * @param context 上下文
     * @return 提交记录列表
     */
    fun readSubmissions(context: Context): List<Submission> {
        val file = File(context.filesDir, FILENAME)
        if (!file.exists()) {
            return emptyList()
        }
        try {
            val gson = Gson()
            val jsonText = file.readText()
            val jsonObject = gson.fromJson(jsonText, com.google.gson.JsonObject::class.java)
            val submissionsArray = jsonObject.getAsJsonArray("submissions")
            val type = object : TypeToken<List<Submission>>() {}.type
            return gson.fromJson(submissionsArray, type) ?: emptyList()
        } catch (e: Exception) {
            Log.e("DataManager", "Error reading submissions", e)
            return emptyList()
        }
    }
}


/**
 * 工具函数：获取最近拍摄的图片（按时间倒序）
 * @param context 上下文
 * @param limit 获取图片的最大数量
 * @return 包含图片URI和时间戳的列表
 */
private fun getRecentImages(context: Context, limit: Int = 10): List<Pair<Uri, Long>> {
    val result = mutableListOf<Pair<Uri, Long>>()
    val projection = arrayOf(
        MediaStore.Images.Media._ID,
        MediaStore.Images.Media.DATE_ADDED
    )
    val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

    try {
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            sortOrder
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val dateIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)

            var count = 0
            while (cursor.moveToNext() && count < limit) {
                val id = cursor.getLong(idIndex)
                val dateAdded = cursor.getLong(dateIndex)
                val uri = ContentUris.withAppendedId(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    id
                )
                result.add(uri to dateAdded)
                count++
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }

    return result
}

/**
 * 智能照片管理器 - 负责检测新拍摄的照片
 * @param context 上下文
 */
class SmartPhotoManager(private val context: Context) {
    private var baselineTimestamp: Long = 0L

    /**
     * 开始拍照会话，记录当前时间戳作为基线
     */
    fun startPhotoSession() {
        val recentImages = getRecentImages(context, 1)
        baselineTimestamp = if (recentImages.isNotEmpty()) {
            recentImages.first().second
        } else {
            System.currentTimeMillis() / 1000
        }
    }

    /**
     * 获取基线时间戳之后拍摄的新照片
     * @return 新照片的URI列表
     */
    fun getNewPhotos(): List<Uri> {
        val recentImages = getRecentImages(context, 20)
        return recentImages
            .filter { (_, timestamp) -> timestamp > baselineTimestamp }
            .sortedBy { (_, timestamp) -> timestamp }
            .map { (uri, _) -> uri }
    }
}

/**
 * 增强版卡槽 UI 组件
 * @param modifier 修饰符
 * @param uri 图片URI，为null表示空槽
 * @param slotLabel 卡槽的默认文字说明，例如："车头"，"驾驶室"
 * @param icon 当前卡槽的图标 Composable
 * @param index 当前卡槽的索引，用于显示不同的图标和标签
 * @param onPhotoSlotBoundsChanged 当卡槽的边界发生变化时调用
 * @param onDragStart 当拖动开始时调用，传递被拖动图片索引和手指在图片上的相对位置
 * @param onDrag 拖动过程中调用
 * @param onDragEnd 拖动结束时调用
 * @param onPhotoClick 点击图片时调用
 */
@Composable
fun PhotoSlot(
    modifier: Modifier = Modifier,
    uri: Uri?,
    slotLabel: String,
    icon: @Composable () -> Unit,
    index: Int,
    onPhotoSlotBoundsChanged: (Int, androidx.compose.ui.geometry.Rect) -> Unit,
    onDragStart: (Int, Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onPhotoClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val hasPhoto = uri != null

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp)) // 圆角调整为 12.dp 匹配设计稿 rounded-lg
            .shadow(
                elevation = 2.dp, // 静态阴影
                shape = RoundedCornerShape(12.dp)
            )
            .background(SurfaceDark) // 卡槽背景色
            .border(
                width = 1.dp, // 边框宽度调整
                color = BorderDark, // 默认边框颜色
                shape = RoundedCornerShape(12.dp)
            )
            .onGloballyPositioned { coordinates ->
                onPhotoSlotBoundsChanged(index, coordinates.boundsInWindow())
            }
            .then(
                if (hasPhoto) {
                    Modifier
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = {
                                    onPhotoClick()
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    onDragStart(index, offset)
                                },
                                onDragEnd = { onDragEnd() },
                                onDragCancel = { onDragEnd() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onDrag(dragAmount)
                                }
                            )
                        }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (hasPhoto) {
            Image(
                painter = rememberAsyncImagePainter(
                    ImageRequest.Builder(context)
                        .data(uri)
                        .size(300) // 保持图片加载尺寸与卡槽大小一致，避免裁剪过度
                        .crossfade(true)
                        .build()
                ),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp)) // 确保图片也被裁剪
            )
        } else {
            // 当没有照片时，显示图标和文字说明
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                icon()
                Spacer(Modifier.height(8.dp))
                Text(
                    text = slotLabel,
                    color = TextDark, // 更新文字颜色
                    fontSize = 16.sp // 增大字体
                )
            }
        }
    }
}


/**
 * 发货单卡槽组件 - 支持多张图片堆叠显示
 * 显示效果:多张图片像书本一样堆叠,顶部的图片会稍微偏移
 * @param modifier 修饰符
 * @param invoicePhotos 发货单照片列表
 * @param slotLabel 卡槽标签
 * @param icon 图标
 * @param index 卡槽索引
 * @param onPhotoSlotBoundsChanged 边界变化回调
 * @param onDragStart 拖动开始回调
 * @param onDrag 拖动中回调
 * @param onDragEnd 拖动结束回调
 * @param onPhotoClick 点击图片时调用
 */
@Composable
fun InvoicePhotoSlot(
    modifier: Modifier = Modifier,
    invoicePhotos: List<Uri?>,
    slotLabel: String,
    icon: @Composable () -> Unit,
    index: Int,
    onPhotoSlotBoundsChanged: (Int, androidx.compose.ui.geometry.Rect) -> Unit,
    onDragStart: (Int, Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onPhotoClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val hasPhotos = invoicePhotos.isNotEmpty()

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(12.dp)
            )
            .background(SurfaceDark)
            .border(
                width = 1.dp,
                color = BorderDark,
                shape = RoundedCornerShape(12.dp)
            )
            .onGloballyPositioned { coordinates ->
                onPhotoSlotBoundsChanged(index, coordinates.boundsInWindow())
            }
            .then(
                if (hasPhotos) {
                    Modifier
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = {
                                    onPhotoClick()
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    onDragStart(index, offset)
                                },
                                onDragEnd = { onDragEnd() },
                                onDragCancel = { onDragEnd() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onDrag(dragAmount)
                                }
                            )
                        }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (hasPhotos) {
            // 显示堆叠的图片效果 - 像照片堆一样
            Box(modifier = Modifier.fillMaxSize()) {
                // 显示最多3层堆叠效果
                val displayCount = minOf(invoicePhotos.size, 3)

                // 从后往前绘制,最新的图片在最上层
                for (i in (displayCount - 1) downTo 0) {
                    val photo = invoicePhotos.getOrNull(i)
                    photo?.let { uri ->
                        val layer = displayCount - 1 - i
                        // 每层向左下偏移,并且有旋转效果
                        val offsetX = -(layer * 6).dp  // 左下偏移(负值向左)
                        val offsetY = (layer * 6).dp   // 向下偏移
                        val rotation = -(layer * 3f)   // 逆时针旋转(负值)

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .offset(x = offsetX, y = offsetY)
                                .graphicsLayer {
                                    // 添加旋转和缩放效果
                                    rotationZ = rotation
                                    scaleX = 1f - (layer * 0.05f) // 后面的层稍微小一点
                                    scaleY = 1f - (layer * 0.05f)
                                }
                                .shadow(
                                    elevation = (2 + layer * 2).dp,  // 层数越多阴影越深
                                    shape = RoundedCornerShape(12.dp),
                                    clip = false
                                )
                        ) {
                            Image(
                                painter = rememberAsyncImagePainter(
                                    ImageRequest.Builder(context)
                                        .data(uri)
                                        .size(300)
                                        .crossfade(true)
                                        .build()
                                ),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        width = 2.dp,
                                        color = Color.White.copy(alpha = 0.8f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                            )
                        }
                    }
                }

                // 如果有多张图片,在右上角显示数量徽章
                if (invoicePhotos.size > 1) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(28.dp)
                            .shadow(
                                elevation = 4.dp,
                                shape = CircleShape
                            )
                            .clip(CircleShape)
                            .background(PrimaryColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${invoicePhotos.size}",
                            color = Color.Black,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            // 空状态:显示图标和标签
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                icon()
                Spacer(Modifier.height(8.dp))
                Text(
                    text = slotLabel,
                    color = TextDark,
                    fontSize = 16.sp
                )
            }
        }
    }
}

/**
 * 图片查看器组件 - 全屏显示图片
 * @param imageUri 要显示的图片URI
 * @param onDismiss 关闭查看器的回调
 */
@Composable
fun ImageViewer(
    imageUri: Uri?,
    onDismiss: () -> Unit
) {
    if (imageUri != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.95f))
                .pointerInput(Unit) {
                    detectDragGestures { _, _ -> }  // 拦截拖动事件
                }
                .zIndex(100f),  // 确保在最上层
            contentAlignment = Alignment.Center
        ) {
            val context = LocalContext.current

            // 图片
            Image(
                painter = rememberAsyncImagePainter(
                    ImageRequest.Builder(context)
                        .data(imageUri)
                        .crossfade(true)
                        .build()
                ),
                contentDescription = "查看图片",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            )

            // 关闭按钮
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.9f))
                    .pointerInput(Unit) {
                        detectTapGestures {
                            onDismiss()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "✕",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }

            // 提示文字
            Text(
                text = "点击关闭按钮或滑动退出",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp)
            )
        }
    }
}

/**
 * 主屏幕组件 - 智能照片上传界面
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartPhotoUploadScreen() {
    val context = LocalContext.current
    val density = LocalDensity.current // 获取 LocalDensity 用于 dp 到 px 的转换

    // 照片状态管理 - 分离发货单和其他照片
    val carFrontPhoto = remember { mutableStateOf<Uri?>(null) } // 车头(索引0)
    val invoicePhotos = remember { mutableStateListOf<Uri?>() } // 发货单(可多张)
    val driverCabinPhoto = remember { mutableStateOf<Uri?>(null) } // 驾驶室
    val carRearPhoto = remember { mutableStateOf<Uri?>(null) } // 车尾

    // 计算已填充的照片总数
    val filledCount by remember {
        derivedStateOf {
            (if (carFrontPhoto.value != null) 1 else 0) +
            invoicePhotos.count { it != null } +
            (if (driverCabinPhoto.value != null) 1 else 0) +
            (if (carRearPhoto.value != null) 1 else 0)
        }
    }

    // 智能照片管理器
    val photoManager = remember { SmartPhotoManager(context) }

    // 是否正在拍照
    var isPhotographing by remember { mutableStateOf(false) }

    // 输入框状态
    var plateNumber by remember { mutableStateOf("") }
    var productName by remember { mutableStateOf("") }

    // 车牌号和产品名称的识别状态
    var isPlateRecognizing by remember { mutableStateOf(false) }
    var isProductRecognizing by remember { mutableStateOf(false) }

    // 综合识别状态：只要有一个识别任务在进行，就为 true
    val isRecognizing by remember {
        derivedStateOf { isPlateRecognizing || isProductRecognizing }
    }

    // 跟踪已识别的URI,避免重复识别(记录URI和对应的识别位置)
    val recognizedPlateUri = remember { mutableStateOf<Uri?>(null) }
    val recognizedProductUri = remember { mutableStateOf<Uri?>(null) }

    // 图片查看状态
    var viewingImageUri by remember { mutableStateOf<Uri?>(null) }

    // 拖放状态
    var draggedItemIndex by remember { mutableStateOf<Int?>(null) } // 被拖动照片的索引: 0=车头, 1=发货单, 2=驾驶室, 3=车尾
    var initialTouchOffsetInSlot by remember { mutableStateOf(Offset.Zero) }
    var currentFingerGlobalPosition by remember { mutableStateOf(Offset.Zero) }
    val photoSlotBounds = remember { mutableStateListOf<androidx.compose.ui.geometry.Rect>().apply { repeat(4) { add(androidx.compose.ui.geometry.Rect.Zero) } } }

    // 权限管理
    val neededPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        Manifest.permission.READ_MEDIA_IMAGES
    else
        Manifest.permission.READ_EXTERNAL_STORAGE

    var permissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, neededPermission) == PackageManager.PERMISSION_GRANTED
        )
    }

    // 处理拖放结束的辅助函数
    fun handleDragEnd(
        draggedIndex: Int?,
        fingerPosition: Offset,
        touchOffset: Offset,
        slotBounds: List<androidx.compose.ui.geometry.Rect>,
        density: androidx.compose.ui.unit.Density,
        carFront: MutableState<Uri?>,
        invoices: MutableList<Uri?>,
        driverCabin: MutableState<Uri?>,
        carRear: MutableState<Uri?>,
        onSwapComplete: () -> Unit
    ) {
        draggedIndex?.let { startIndex ->
            // 计算拖动图片被放置时的左上角位置
            val droppedImageTopLeft = fingerPosition - touchOffset

            // 浮动图片的大小是 100.dp，所以中心点偏移是 50.dp
            val floatingImageHalfSizePx = with(density) { 50.dp.toPx() }
            val droppedImageCenter = droppedImageTopLeft + Offset(floatingImageHalfSizePx, floatingImageHalfSizePx)

            // 找到目标卡槽
            var targetIndex: Int? = null
            for (i in slotBounds.indices) {
                if (i != startIndex && slotBounds[i].contains(droppedImageCenter)) {
                    targetIndex = i
                    break
                }
            }

            targetIndex?.let { endIndex ->
                // 获取起始和目标位置的照片数据
                val startPhoto = when (startIndex) {
                    0 -> carFront.value
                    1 -> invoices.firstOrNull()  // 发货单拖动首张
                    2 -> driverCabin.value
                    3 -> carRear.value
                    else -> null
                }

                val endPhoto = when (endIndex) {
                    0 -> carFront.value
                    1 -> invoices.firstOrNull()
                    2 -> driverCabin.value
                    3 -> carRear.value
                    else -> null
                }

                // 执行交换
                when (startIndex) {
                    0 -> carFront.value = endPhoto
                    1 -> if (invoices.isNotEmpty()) invoices[0] = endPhoto
                    2 -> driverCabin.value = endPhoto
                    3 -> carRear.value = endPhoto
                }

                when (endIndex) {
                    0 -> carFront.value = startPhoto
                    1 -> {
                        if (invoices.isEmpty()) {
                            invoices.add(startPhoto)
                        } else {
                            invoices[0] = startPhoto
                        }
                    }
                    2 -> driverCabin.value = startPhoto
                    3 -> carRear.value = startPhoto
                }

                // 交换完成后触发OCR识别
                onSwapComplete()
            }
        }
    }

    // 触发OCR识别的辅助函数
    fun triggerOcrRecognition() {
        // 检查"车头"照片是否需要识别
        carFrontPhoto.value?.let { uri ->
            if (uri != recognizedPlateUri.value && !isPlateRecognizing) {
                isPlateRecognizing = true
                recognizedPlateUri.value = uri
                OcrService.recognizePlate(context, uri) { result ->
                    plateNumber = result ?: "识别失败"
                    isPlateRecognizing = false
                }
            }
        }

        // 检查"发货单"第一张照片是否需要识别
        if (invoicePhotos.isNotEmpty()) {
            invoicePhotos[0]?.let { uri ->
                if (uri != recognizedProductUri.value && !isProductRecognizing) {
                    isProductRecognizing = true
                    recognizedProductUri.value = uri
                    OcrService.recognizeProductName(context, uri) { result ->
                        productName = result ?: "识别失败"
                        isProductRecognizing = false
                    }
                }
            }
        }
    }

    // 创建自定义样式配置 - 现代化底部UI设计
    fun createPictureSelectorStyle(): PictureSelectorStyle {
        val primaryColor = android.graphics.Color.parseColor("#10B981")    // 主色 - 绿色
        val darkColor = android.graphics.Color.parseColor("#0D1117")      // 深色背景
        val whiteColor = android.graphics.Color.WHITE
        val lightGrayColor = android.graphics.Color.parseColor("#F3F4F6") // 浅灰背景
        val textGrayColor = android.graphics.Color.parseColor("#6B7280")  // 文字灰色
        val darkGrayColor = android.graphics.Color.parseColor("#374151")  // 深灰文字

        return PictureSelectorStyle().apply {
            // 标题栏样式 - 现代简洁风格
            titleBarStyle = TitleBarStyle().apply {
                titleTextColor = darkColor                                      // 标题文字颜色：深色
                titleBackgroundColor = whiteColor                               // 标题栏背景：白色
                titleTextSize = 18
                isDisplayTitleBarLine = true                                    // 显示标题栏分隔线
            }

            // 底部导航栏样式 - 重新设计，扩大点击区域
            bottomBarStyle = BottomNavBarStyle().apply {
                // 底部栏背景 - 使用白色背景
                bottomNarBarBackgroundColor = whiteColor

                // 预览按钮样式 - 左侧文字按钮（放大字体和点击区域）
                bottomPreviewNormalTextColor = textGrayColor
                bottomPreviewSelectTextColor = primaryColor
                bottomPreviewNormalTextSize = 18  // 预览按钮文字放大

                // 完成按钮样式 - 右侧主要按钮（渐变绿色背景，放大尺寸）
                bottomSelectNumResources = liuliangbin.com.car.R.drawable.picture_complete_button_bg
                bottomSelectNumTextColor = whiteColor
                bottomSelectNumTextSize = 22  // 完成按钮中的数字大小
                bottomEditorTextColor = whiteColor
                bottomEditorTextSize = 22  // 完成按钮文字放大到22sp

                // 原图按钮样式
                bottomOriginalTextColor = darkGrayColor
                bottomOriginalTextSize = 18  // 原图按钮文字放大
            }
        }
    }

    // 使用 PictureSelector 打开图片选择器
    fun openPictureSelector() {
        Log.d("PictureSelector", "Opening gallery with fast sliding select enabled")
        PictureSelector.create(context as ComponentActivity)
            .openGallery(SelectMimeType.ofImage())
            .setSelectionMode(com.luck.picture.lib.config.SelectModeConfig.MULTIPLE) // 明确设置为多选模式
            .setMaxSelectNum(10) // 最多选择10张
            .setMinSelectNum(1) // 至少选择1张
            .isDisplayCamera(false) // 不显示相机按钮，因为我们有独立的拍照按钮
            .isGif(false) // 不支持GIF
            .setImageEngine(CoilEngine.createCoilEngine()) // 使用Coil加载图片（更轻量）
            .setSelectorUIStyle(createPictureSelectorStyle()) // 设置自定义样式
            .isMaxSelectEnabledMask(true) // 达到最大选择数量时显示遮罩
            .isDirectReturnSingle(false) // 单选时不直接返回，需要点击完成
            .isSelectZoomAnim(true) // 选择时的缩放动画
            .setQuerySandboxDir(null) // 不查询沙盒目录
            .isOriginalControl(false) // 不显示原图控制
            .isDisplayTimeAxis(true) // 显示时间轴
            .isOpenClickSound(false) // 不开启点击声音
            .isFastSlidingSelect(true) // 启用滑动多选功能（长按并滑动快速选择多张图片）
            .forResult(object : OnResultCallbackListener<LocalMedia> {
                override fun onResult(result: ArrayList<LocalMedia>) {
                    // 转换为Uri列表
                    val uris = result.mapNotNull { media ->
                        media.availablePath?.let { path ->
                            if (path.startsWith("content://")) {
                                Uri.parse(path)
                            } else {
                                Uri.fromFile(File(path))
                            }
                        }
                    }

                    Log.d("PictureSelector", "Selected ${uris.size} images")
                    Toast.makeText(context, "已选择 ${uris.size} 张图片", Toast.LENGTH_SHORT).show()

                    fillPhotosToSlots(carFrontPhoto, invoicePhotos, driverCabinPhoto, carRearPhoto, uris)
                    // 触发OCR识别
                    triggerOcrRecognition()
                }

                override fun onCancel() {
                    Log.d("PictureSelector", "User cancelled")
                }
            })
    }


    // 相机启动器
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        isPhotographing = false
        val newPhotos = photoManager.getNewPhotos()

        if (newPhotos.isNotEmpty()) {
            fillPhotosToSlots(carFrontPhoto, invoicePhotos, driverCabinPhoto, carRearPhoto, newPhotos)
            // 触发OCR识别
            triggerOcrRecognition()
        }
    }


    // 启动拍照会话
    fun startPhotoSession(manager: SmartPhotoManager) {
        manager.startPhotoSession()
        isPhotographing = true
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        cameraLauncher.launch(intent)
    }

    // 权限请求启动器
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
            granted ->
        permissionGranted = granted
        if (granted) {
            // 在权限授予后，可以根据用户意图决定是拍照还是选相册，这里默认不做操作
            // 用户需要再次点击按钮
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        color = BackgroundDark // 使用更新后的背景色
    ) {
        // 使用Box包裹，以便在拖动时可以绘制浮动的可组合项
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp), // 减小内边距以适应小屏幕
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 标题
                Text("智能拍照上传", fontSize = 20.sp, color = TextDark, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("请上传:车头、发货单(可多张)、驾驶室、车尾", fontSize = 12.sp, color = SubtextDark)
                Spacer(Modifier.height(12.dp))

                // 车牌号输入框
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "车牌号",
                        color = SubtextDark,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = plateNumber,
                            onValueChange = { plateNumber = it },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = TextStyle(color = TextDark, fontSize = 16.sp), // 字体大小调整
                            placeholder = { Text("自动识别或手动输入", color = SubtextDark.copy(alpha = 0.6f), fontSize = 16.sp) },
                            shape = RoundedCornerShape(12.dp), // 圆角调整
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = SurfaceDark,
                                unfocusedContainerColor = SurfaceDark,
                                disabledContainerColor = SurfaceDark,
                                focusedBorderColor = PrimaryColor, // 聚焦边框颜色
                                unfocusedBorderColor = BorderDark, // 非聚焦边框颜色
                                cursorColor = PrimaryColor
                            ),
                            singleLine = true
                        )
                        if (isPlateRecognizing) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 12.dp) // 调整位置
                                    .size(24.dp),
                                color = PrimaryColor,
                                strokeWidth = 2.dp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))

                // 产品名称输入框
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "产品名称",
                        color = SubtextDark,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = productName,
                            onValueChange = { productName = it },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = TextStyle(color = TextDark, fontSize = 16.sp), // 字体大小调整
                            placeholder = { Text("自动识别或手动输入", color = SubtextDark.copy(alpha = 0.6f), fontSize = 16.sp) },
                            shape = RoundedCornerShape(12.dp), // 圆角调整
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = SurfaceDark,
                                unfocusedContainerColor = SurfaceDark,
                                disabledContainerColor = SurfaceDark,
                                focusedBorderColor = PrimaryColor,
                                unfocusedBorderColor = BorderDark,
                                cursorColor = PrimaryColor
                            ),
                            singleLine = true
                        )

                        if (isProductRecognizing) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 12.dp) // 调整位置
                                    .size(24.dp),
                                color = PrimaryColor,
                                strokeWidth = 2.dp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))

                // 照片卡槽区域 (2x2布局)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 第一行: 车头 + 发货单
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 车头
                        PhotoSlot(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f),
                            uri = carFrontPhoto.value,
                            slotLabel = "车头",
                            icon = { Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = SubtextDark, modifier = Modifier.size(48.dp)) },
                            index = 0,
                            onPhotoSlotBoundsChanged = { idx, bounds -> photoSlotBounds[idx] = bounds },
                            onDragStart = { idx, touchPosition ->
                                draggedItemIndex = idx
                                initialTouchOffsetInSlot = touchPosition
                                currentFingerGlobalPosition = photoSlotBounds[idx].topLeft + touchPosition
                            },
                            onDrag = { dragAmount ->
                                currentFingerGlobalPosition += dragAmount
                            },
                            onDragEnd = {
                                handleDragEnd(
                                    draggedItemIndex,
                                    currentFingerGlobalPosition,
                                    initialTouchOffsetInSlot,
                                    photoSlotBounds,
                                    density,
                                    carFrontPhoto,
                                    invoicePhotos,
                                    driverCabinPhoto,
                                    carRearPhoto
                                ) {
                                    triggerOcrRecognition()
                                }
                                draggedItemIndex = null
                                initialTouchOffsetInSlot = Offset.Zero
                                currentFingerGlobalPosition = Offset.Zero
                            },
                            onPhotoClick = {
                                viewingImageUri = carFrontPhoto.value
                            }
                        )

                        // 发货单(支持多张堆叠显示)
                        InvoicePhotoSlot(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f),
                            invoicePhotos = invoicePhotos,
                            slotLabel = "发货送货单",
                            icon = { Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = SubtextDark, modifier = Modifier.size(48.dp)) },
                            index = 1,
                            onPhotoSlotBoundsChanged = { idx, bounds -> photoSlotBounds[idx] = bounds },
                            onDragStart = { idx, touchPosition ->
                                draggedItemIndex = idx
                                initialTouchOffsetInSlot = touchPosition
                                currentFingerGlobalPosition = photoSlotBounds[idx].topLeft + touchPosition
                            },
                            onDrag = { dragAmount ->
                                currentFingerGlobalPosition += dragAmount
                            },
                            onDragEnd = {
                                handleDragEnd(
                                    draggedItemIndex,
                                    currentFingerGlobalPosition,
                                    initialTouchOffsetInSlot,
                                    photoSlotBounds,
                                    density,
                                    carFrontPhoto,
                                    invoicePhotos,
                                    driverCabinPhoto,
                                    carRearPhoto
                                ) {
                                    triggerOcrRecognition()
                                }
                                draggedItemIndex = null
                                initialTouchOffsetInSlot = Offset.Zero
                                currentFingerGlobalPosition = Offset.Zero
                            },
                            onPhotoClick = {
                                // 点击查看发货单第一张(最上面的那张)
                                viewingImageUri = invoicePhotos.firstOrNull()
                            }
                        )
                    }

                    // 第二行: 驾驶室 + 车尾
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 驾驶室
                        PhotoSlot(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f),
                            uri = driverCabinPhoto.value,
                            slotLabel = "驾驶室",
                            icon = { Icon(Icons.Filled.EventSeat, contentDescription = null, tint = SubtextDark, modifier = Modifier.size(48.dp)) },
                            index = 2,
                            onPhotoSlotBoundsChanged = { idx, bounds -> photoSlotBounds[idx] = bounds },
                            onDragStart = { idx, touchPosition ->
                                draggedItemIndex = idx
                                initialTouchOffsetInSlot = touchPosition
                                currentFingerGlobalPosition = photoSlotBounds[idx].topLeft + touchPosition
                            },
                            onDrag = { dragAmount ->
                                currentFingerGlobalPosition += dragAmount
                            },
                            onDragEnd = {
                                handleDragEnd(
                                    draggedItemIndex,
                                    currentFingerGlobalPosition,
                                    initialTouchOffsetInSlot,
                                    photoSlotBounds,
                                    density,
                                    carFrontPhoto,
                                    invoicePhotos,
                                    driverCabinPhoto,
                                    carRearPhoto
                                ) {
                                    triggerOcrRecognition()
                                }
                                draggedItemIndex = null
                                initialTouchOffsetInSlot = Offset.Zero
                                currentFingerGlobalPosition = Offset.Zero
                            }
                        )

                        // 车尾
                        PhotoSlot(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f),
                            uri = carRearPhoto.value,
                            slotLabel = "车尾",
                            icon = { Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = SubtextDark, modifier = Modifier.size(48.dp)) },
                            index = 3,
                            onPhotoSlotBoundsChanged = { idx, bounds -> photoSlotBounds[idx] = bounds },
                            onDragStart = { idx, touchPosition ->
                                draggedItemIndex = idx
                                initialTouchOffsetInSlot = touchPosition
                                currentFingerGlobalPosition = photoSlotBounds[idx].topLeft + touchPosition
                            },
                            onDrag = { dragAmount ->
                                currentFingerGlobalPosition += dragAmount
                            },
                            onDragEnd = {
                                handleDragEnd(
                                    draggedItemIndex,
                                    currentFingerGlobalPosition,
                                    initialTouchOffsetInSlot,
                                    photoSlotBounds,
                                    density,
                                    carFrontPhoto,
                                    invoicePhotos,
                                    driverCabinPhoto,
                                    carRearPhoto
                                ) {
                                    triggerOcrRecognition()
                                }
                                draggedItemIndex = null
                                initialTouchOffsetInSlot = Offset.Zero
                                currentFingerGlobalPosition = Offset.Zero
                            }
                        )
                    }
                }

                // 操作按钮区域
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 拍照和相册按钮
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 智能拍照按钮
                        Button(
                            onClick = {
                                if (!permissionGranted) {
                                    permissionLauncher.launch(neededPermission)
                                    return@Button
                                }
                                startPhotoSession(photoManager)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryColor,
                                disabledContainerColor = PrimaryColor.copy(alpha = 0.5f)
                            ),
                            enabled = !isPhotographing && !isRecognizing
                        ) {
                            Text(
                                text = "智能拍照",
                                color = Color.Black,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // 从相册选择按钮
                        OutlinedButton(
                            onClick = {
                                if (!permissionGranted) {
                                    permissionLauncher.launch(neededPermission)
                                    return@OutlinedButton
                                }
                                // 使用 PictureSelector 打开图片选择器
                                openPictureSelector()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(2.dp, PrimaryColor),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = PrimaryColor
                            ),
                            enabled = !isPhotographing && !isRecognizing
                        ) {
                            Text("从相册选择", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(8.dp))

                    // 重置和提交按钮
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 重置按钮
                        OutlinedButton(
                            onClick = {
                                carFrontPhoto.value = null
                                invoicePhotos.clear()
                                driverCabinPhoto.value = null
                                carRearPhoto.value = null
                                isPhotographing = false
                                plateNumber = ""
                                productName = ""
                                isPlateRecognizing = false
                                isProductRecognizing = false
                                recognizedPlateUri.value = null
                                recognizedProductUri.value = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(2.dp, PrimaryColor),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = PrimaryColor,
                                containerColor = Color.Transparent
                            )
                        ) {
                            Text("重置", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }

                        // 提交按钮
                        Button(
                            onClick = {
                                DataManager.saveSubmission(
                                    context = context,
                                    plateNumber = plateNumber,
                                    productName = productName,
                                    carFrontUri = carFrontPhoto.value?.toString(),
                                    invoiceUris = invoicePhotos.mapNotNull { it?.toString() },
                                    driverCabinUri = driverCabinPhoto.value?.toString(),
                                    carRearUri = carRearPhoto.value?.toString()
                                )

                                Toast.makeText(context, "提交成功！", Toast.LENGTH_SHORT).show()

                                carFrontPhoto.value = null
                                invoicePhotos.clear()
                                driverCabinPhoto.value = null
                                carRearPhoto.value = null
                                plateNumber = ""
                                productName = ""
                                recognizedPlateUri.value = null
                                recognizedProductUri.value = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(24.dp),
                            enabled = filledCount >= 4 && plateNumber.isNotBlank() && productName.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (filledCount >= 4 && plateNumber.isNotBlank() && productName.isNotBlank()) PrimaryColor else BorderDark,
                                contentColor = if (filledCount >= 4 && plateNumber.isNotBlank() && productName.isNotBlank()) Color.Black else SubtextDark
                            )
                        ) {
                            Text("提交", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // 进度提示
                    if (isPhotographing || isRecognizing) {
                        Row(
                            modifier = Modifier.padding(top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = SubtextDark,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            val statusText = if (isPhotographing) "请拍照..." else "识别中..."
                            Text(statusText, color = SubtextDark, fontSize = 12.sp)
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    // 底部指示器
                    Box(
                        modifier = Modifier
                            .width(100.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(BorderDark)
                    )
                }
            }

            // 绘制被拖动的图片
            draggedItemIndex?.let { index ->
                val draggedUri = when (index) {
                    0 -> carFrontPhoto.value
                    1 -> invoicePhotos.firstOrNull()  // 发货单拖动首张
                    2 -> driverCabinPhoto.value
                    3 -> carRearPhoto.value
                    else -> null
                }

                draggedUri?.let { uri ->
                    val imageTopLeftOffset = currentFingerGlobalPosition - initialTouchOffsetInSlot
                    Image(
                        painter = rememberAsyncImagePainter(
                            ImageRequest.Builder(context)
                                .data(uri)
                                .size(300)
                                .crossfade(true)
                                .build()
                        ),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = imageTopLeftOffset.x.roundToInt(),
                                    y = imageTopLeftOffset.y.roundToInt()
                                )
                            }
                            .size(100.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .zIndex(1f)
                    )
                }
            }

            // 图片查看器 (在最上层)
            ImageViewer(
                imageUri = viewingImageUri,
                onDismiss = {
                    viewingImageUri = null
                }
            )
        }
    }
}

/**
 * 将新照片填充到卡槽中
 * 填充顺序: 车头 -> 驾驶室 -> 车尾 -> 发货单(1-10张)
 * 符合用户习惯: 先拍车的各个角度,最后拍发货单
 * @param carFront 车头照片
 * @param invoices 发货单照片列表
 * @param driverCabin 驾驶室照片
 * @param carRear 车尾照片
 * @param newPhotos 新的照片列表
 */
private fun fillPhotosToSlots(
    carFront: MutableState<Uri?>,
    invoices: MutableList<Uri?>,
    driverCabin: MutableState<Uri?>,
    carRear: MutableState<Uri?>,
    newPhotos: List<Uri>
) {
    val MAX_INVOICE_PHOTOS = 10 // 发货单最多10张

    for (newPhoto in newPhotos) {
        // 跳过重复的照片
        if (carFront.value == newPhoto ||
            invoices.contains(newPhoto) ||
            driverCabin.value == newPhoto ||
            carRear.value == newPhoto) {
            continue
        }

        // 填充顺序: 车头 -> 驾驶室 -> 车尾 -> 发货单
        when {
            carFront.value == null -> carFront.value = newPhoto
            driverCabin.value == null -> driverCabin.value = newPhoto
            carRear.value == null -> carRear.value = newPhoto
            invoices.size < MAX_INVOICE_PHOTOS -> invoices.add(newPhoto)  // 发货单1-10张
            else -> break // 所有位置都已填满
        }
    }
}

/**
 * MainActivity
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 配置窗口以支持边到边显示，让内容延伸到系统栏后面
        WindowCompat.setDecorFitsSystemWindows(window, false)

        setContent {
            MaterialTheme {
                SmartPhotoUploadScreen()
            }
        }
    }
}