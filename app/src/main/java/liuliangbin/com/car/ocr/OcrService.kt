package liuliangbin.com.car.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import okhttp3.*
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException

/**
 * 百度OCR服务封装对象。
 *
 * 负责处理所有与百度OCR API相关的网络请求，主要功能包括：
 * 1. 异步获取API访问令牌 (access_token) 并进行缓存。
 * 2. 在上传前对图片进行压缩，然后进行Base64编码。
 * 3. 调用百度车牌识别API，并解析返回结果。
 * 4. 调用百度通用文字识别API（用于识别发货单），并根据简单规则提取产品名称。
 *
 * @author liuliangbin
 */
object OcrService {

    // 日志标签，方便在Logcat中过滤和调试
    private const val TAG = "OcrService"

    // OkHttp客户端单例，用于高效地发送所有网络请求
    private val client = OkHttpClient()

    // 您的百度OCR API凭证 (建议存储在更安全的地方，例如 build.gradle 或 local.properties)
    private const val API_KEY = "K14TTsYGEHNjoaqVisDAdBdV" // 已更正为正确的API Key
    private const val SECRET_KEY = "zJdyP6pfXQwQHzFBnDbw8wzy3EEGenlU" // 已更正为正确的Secret Key

    // 百度API的各个端点URL
    private const val AUTH_URL = "https://aip.baidubce.com/oauth/2.0/token" // 获取access_token
    private const val PLATE_OCR_URL = "https://aip.baidubce.com/rest/2.0/ocr/v1/license_plate" // 车牌识别
    private const val GENERAL_OCR_URL = "https://aip.baidubce.com/rest/2.0/ocr/v1/accurate_basic" // 通用文字识别（高精度版）

    // 图片最长边的最大尺寸，单位：像素。超过此尺寸的图片将被等比缩放。
    private const val MAX_DIMENSION = 1920

    // 用于在内存中缓存access_token，避免每次API调用都重新请求，提高效率
    @Volatile // 确保多线程环境下的可见性
    private var accessToken: String? = null

    /**
     * 异步获取百度云OCR API的认证 `access_token`。
     * 该方法会优先返回内存中缓存的token。如果token不存在或已失效，则会发起网络请求获取。
     *
     * @param callback 回调函数。成功时，返回非空的token字符串；失败时，返回null。
     */
    private fun getAuthToken(callback: (String?) -> Unit) {
        accessToken?.let {
            callback(it)
            return
        }

        val url = "$AUTH_URL?grant_type=client_credentials&client_id=$API_KEY&client_secret=$SECRET_KEY"
        val request = Request.Builder().url(url).build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e(TAG, "获取access_token网络请求失败", e)
                callback(null)
            }

            override fun onResponse(call: Call, response: Response) {
                if (!response.isSuccessful) {
                    Log.e(TAG, "获取access_token响应失败: ${response.code} ${response.message}")
                    callback(null)
                    return
                }
                try {
                    val json = response.body?.string()?.let { JSONObject(it) }
                    val token = json?.optString("access_token")
                    if (token.isNullOrEmpty()) {
                        Log.e(TAG, "从响应中未能解析出access_token: ${json?.toString()}")
                        callback(null)
                    } else {
                        accessToken = token
                        callback(accessToken)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "解析access_token响应JSON时发生异常", e)
                    callback(null)
                }
            }
        })
    }

    /**
     * 计算 BitmapFactory.Options.inSampleSize 的值。
     * 这个值用于在解码图片时进行下采样，从而在不加载整个大图到内存的情况下，获得一个较小尺寸的图片。
     *
     * @param options 包含原始图片尺寸的 BitmapFactory.Options 对象。
     * @param reqWidth 期望的宽度。
     * @param reqHeight 期望的高度。
     * @return 计算出的 inSampleSize 值 (总是2的幂)。
     */
    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val (height: Int, width: Int) = options.run { outHeight to outWidth }
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight: Int = height / 2
            val halfWidth: Int = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    /**
     * 根据 URI 压缩图片并返回其字节数组。
     *
     * @param context 上下文。
     * @param uri 图片的URI。
     * @return 压缩后的JPEG图片字节数组，如果失败则返回null。
     */
    private fun compressImageFromUri(context: Context, uri: Uri): ByteArray? {
        try {
            // 步骤1：只解码图片的边界（尺寸），不加载整个图片到内存
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }

            val originalWidth = options.outWidth
            val originalHeight = options.outHeight
            if (originalWidth <= 0 || originalHeight <= 0) return null

            // 步骤2：根据 MAX_DIMENSION 计算目标尺寸和 inSampleSize
            val targetWidth: Int
            val targetHeight: Int
            if (originalWidth > originalHeight) {
                targetWidth = MAX_DIMENSION
                targetHeight = (originalHeight * (MAX_DIMENSION.toFloat() / originalWidth)).toInt()
            } else {
                targetHeight = MAX_DIMENSION
                targetWidth = (originalWidth * (MAX_DIMENSION.toFloat() / originalHeight)).toInt()
            }
            options.inSampleSize = calculateInSampleSize(options, targetWidth, targetHeight)
            options.inJustDecodeBounds = false

            // 步骤3：使用计算出的 inSampleSize 解码图片，得到一个较小的 Bitmap
            val downsampledBitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            } ?: return null

            // 步骤4 (可选但推荐): 将下采样后的图片精确缩放到目标尺寸
            val scaledBitmap = Bitmap.createScaledBitmap(downsampledBitmap, targetWidth, targetHeight, true)
            if (scaledBitmap != downsampledBitmap) {
                downsampledBitmap.recycle() // 回收不再需要的Bitmap
            }

            // 步骤5：将最终的 Bitmap 压缩为 JPEG 格式
            val outputStream = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream) // 85% 的质量
            scaledBitmap.recycle()

            return outputStream.toByteArray()
        } catch (e: Exception) {
            Log.e(TAG, "从URI压缩图片失败", e)
            return null
        }
    }

    /**
     * 将指定的图片URI内容转换为Base64编码的字符串。
     * 在转换之前，会先对图片进行压缩，以减小数据大小。
     *
     * @param context 上下文对象，用于访问ContentResolver。
     * @param uri 需要转换的图片的URI。
     * @return 转换成功后的Base64字符串；如果压缩、读取或编码失败，则返回null。
     */
    private fun uriToBase64(context: Context, uri: Uri): String? {
        return try {
            // 步骤1：压缩图片并获取其字节数组
            val compressedBytes = compressImageFromUri(context, uri)
                ?: throw IOException("图片压缩失败")

            // 步骤2：将压缩后的字节数组编码为Base64字符串
            Base64.encodeToString(compressedBytes, Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e(TAG, "URI到Base64的转换过程中发生异常", e)
            null
        }
    }


    /**
     * 调用百度API识别车牌号。
     *
     * @param context 上下文对象。
     * @param imageUri 包含车牌的图片URI。
     * @param callback 回调函数。识别成功时，返回车牌号字符串；识别失败或未找到车牌时，返回null。
     */
    fun recognizePlate(context: Context, imageUri: Uri, callback: (String?) -> Unit) {
        getAuthToken { token ->
            if (token == null) {
                Log.e(TAG, "车牌识别失败，因为未能获取access_token")
                callback(null)
                return@getAuthToken
            }

            val base64Image = uriToBase64(context, imageUri)
            if (base64Image == null) {
                Log.e(TAG, "车牌识别失败，因为图片压缩或Base64编码失败")
                callback(null)
                return@getAuthToken
            }

            val requestBody = FormBody.Builder()
                .add("image", base64Image)
                .build()

            val request = Request.Builder()
                .url("$PLATE_OCR_URL?access_token=$token")
                .post(requestBody)
                .build()

            client.newCall(request).enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    Log.e(TAG, "车牌识别网络请求失败", e)
                    callback(null)
                }

                override fun onResponse(call: Call, response: Response) {
                    val responseBody = response.body?.string()
                    if (!response.isSuccessful) {
                        Log.e(TAG, "车牌识别API响应失败: ${response.code} $responseBody")
                        callback(null)
                        return
                    }
                    try {
                        val json = responseBody?.let { JSONObject(it) }
                        val plateNumber = json?.optJSONObject("words_result")?.optString("number")
                        if (plateNumber.isNullOrEmpty()) {
                            Log.w(TAG, "百度API未能识别到车牌号，原始响应: $responseBody")
                            callback(null)
                        } else {
                            callback(plateNumber)
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "解析车牌识别结果JSON时发生异常", e)
                        callback(null)
                    }
                }
            })
        }
    }

    /**
     * 调用百度API识别发货单中的产品名称。
     * @param context 上下文对象。
     * @param imageUri 发货单照片的URI。
     * @param callback 回调函数。找到可能的产品名称时返回该字符串，否则返回null。
     */
    fun recognizeProductName(context: Context, imageUri: Uri, callback: (String?) -> Unit) {
        getAuthToken { token ->
            if (token == null) {
                Log.e(TAG, "发货单识别失败，因为未能获取access_token")
                callback(null)
                return@getAuthToken
            }

            val base64Image = uriToBase64(context, imageUri)
            if (base64Image == null) {
                Log.e(TAG, "发货单识别失败，因为图片压缩或Base64编码失败")
                callback(null)
                return@getAuthToken
            }

            val requestBody = FormBody.Builder()
                .add("image", base64Image)
                .build()

            val request = Request.Builder()
                .url("$GENERAL_OCR_URL?access_token=$token")
                .post(requestBody)
                .build()

            client.newCall(request).enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    Log.e(TAG, "发货单识别网络请求失败", e)
                    callback(null)
                }

                override fun onResponse(call: Call, response: Response) {
                    val responseBody = response.body?.string()
                    if (!response.isSuccessful) {
                        Log.e(TAG, "发货单识别API响应失败: ${response.code} $responseBody")
                        callback(null)
                        return
                    }
                    try {
                        val json = responseBody?.let { JSONObject(it) }
                        val wordsResult = json?.optJSONArray("words_result")

                        if (wordsResult == null || wordsResult.length() == 0) {
                            Log.w(TAG, "百度API未在发货单图片中识别到任何文字，原始响应: $responseBody")
                            callback(null)
                            return
                        }

                        var productName: String? = null
                        var foundProductNameHeaderIndex: Int = -1 // 用于记录“产品名称”header的索引

                        // 第一次遍历，优先识别白色过磅单中的“品名:”
                        for (i in 0 until wordsResult.length()) {
                            val line = wordsResult.optJSONObject(i)?.optString("words", "")?.trim() ?: ""

                            if (line.startsWith("品名:") || line.startsWith("品名：")) {
                                var candidate = ""
                                if (line.startsWith("品名:")) {
                                    candidate = line.substringAfter("品名:", "").trim()
                                } else if (line.startsWith("品名：")) {
                                    candidate = line.substringAfter("品名：", "").trim()
                                }

                                if (candidate.isNotEmpty()) {
                                    productName = candidate
                                    break // 找到精确匹配，立即退出
                                }
                            }
                        }

                        // 如果“品名:”没有识别到，则尝试识别黄色送货单中的“产品名称”
                        if (productName.isNullOrBlank()) {
                            // 第二次遍历，查找“产品名称”header的索引
                            for (i in 0 until wordsResult.length()) {
                                val line = wordsResult.optJSONObject(i)?.optString("words", "")?.trim() ?: ""
                                if (line.contains("产品名称")) {
                                    foundProductNameHeaderIndex = i
                                    break // 找到header，记录索引并跳出
                                }
                            }

                            // 如果找到了“产品名称”header，则查找其紧邻的下一行非空文本作为产品名称
                            if (foundProductNameHeaderIndex != -1) {
                                for (i in (foundProductNameHeaderIndex + 1) until wordsResult.length()) {
                                    val line = wordsResult.optJSONObject(i)?.optString("words", "")?.trim() ?: ""
                                    if (line.isNotEmpty()) {
                                        productName = line
                                        break // 找到产品名称，立即退出
                                    }
                                }
                            }
                        }

                        // 如果以上特定规则都未能识别到，可以考虑一个更通用的回退策略，例如取第一个看起来像产品名称的词
                        // 但根据用户要求精确识别，目前不加入广泛的通用回退，以避免误识别
                        // if (productName.isNullOrBlank() && wordsResult.length() > 0) {
                        //     productName = wordsResult.optJSONObject(0)?.optString("words")?.trim()
                        // }

                        callback(productName)

                    } catch (e: Exception) {
                        Log.e(TAG, "解析发货单识别结果JSON时发生异常", e)
                        callback(null)
                    }
                }
            })
        }
    }
}