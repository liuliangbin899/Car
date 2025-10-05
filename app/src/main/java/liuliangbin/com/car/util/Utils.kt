package liuliangbin.com.car.util

import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.util.Log
import java.io.File

/**
 * 通知系统媒体扫描器扫描指定的文件，使其出现在媒体库中。
 * 这对于通过非标准方式（例如 adb push、将文件复制到应用私有目录等）添加到设备存储中的图片、视频等文件非常有用。
 * 注意：如果文件是通过标准系统相册选择器（如 ACTION_PICK 或 ACTION_GET_CONTENT）获取的，
 * 那么返回的 URI 通常已经是 content:// 类型，并且文件已在媒体库中，无需再次扫描。
 *
 * @param context 上下文，用于获取 MediaScannerConnection 实例。
 * @param filePath 要扫描的文件的绝对路径。
 * @param mimeType 文件的MIME类型，例如 "image/jpeg" 或 "image/png"。如果为 null，系统会尝试自动检测。
 * @param callback 扫描完成后的回调函数，提供文件的URI（如果成功）。
 */
fun scanFileForMediaStore(context: Context, filePath: String, mimeType: String? = null, callback: ((uri: Uri?) -> Unit)? = null) {
    MediaScannerConnection.scanFile(context, arrayOf(filePath), arrayOf(mimeType)) { path, uri ->
        Log.i("MediaScannerUtil", "文件扫描完成: 路径 -> $path, URI -> $uri")
        callback?.invoke(uri)
    }
}
