package liuliangbin.com.car.data

/**
 * OCR 识别结果的数据类。
 * 包含车牌识别结果、产品名称识别结果和可能的错误信息。
 */
data class OcrResult(
    val licensePlate: String? = null,
    val productName: String? = null,
    val errorMessage: String? = null
)
