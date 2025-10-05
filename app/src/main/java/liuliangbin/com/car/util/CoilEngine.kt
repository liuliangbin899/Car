package liuliangbin.com.car.util

import android.content.Context
import android.widget.ImageView
import coil.load
import coil.size.Scale
import coil.transform.RoundedCornersTransformation
import com.luck.picture.lib.engine.ImageEngine
import com.luck.picture.lib.utils.ActivityCompatHelper

/**
 * Coil 图片加载引擎
 * 用于 PictureSelector 加载图片
 * 相比Glide更轻量，更适合Kotlin项目
 */
class CoilEngine private constructor() : ImageEngine {

    override fun loadImage(context: Context, url: String, imageView: ImageView) {
        if (!ActivityCompatHelper.assertValidRequest(context)) {
            return
        }
        imageView.load(url) {
            crossfade(true)
        }
    }

    override fun loadImage(
        context: Context,
        imageView: ImageView,
        url: String,
        maxWidth: Int,
        maxHeight: Int
    ) {
        if (!ActivityCompatHelper.assertValidRequest(context)) {
            return
        }
        imageView.load(url) {
            size(maxWidth, maxHeight)
            crossfade(true)
        }
    }

    override fun loadAlbumCover(context: Context, url: String, imageView: ImageView) {
        if (!ActivityCompatHelper.assertValidRequest(context)) {
            return
        }
        imageView.load(url) {
            size(180, 180)
            scale(Scale.FIT)
            transformations(RoundedCornersTransformation(8f))
            crossfade(true)
        }
    }

    override fun loadGridImage(context: Context, url: String, imageView: ImageView) {
        if (!ActivityCompatHelper.assertValidRequest(context)) {
            return
        }
        imageView.load(url) {
            size(200, 200)
            scale(Scale.FILL)
            crossfade(true)
        }
    }

    override fun pauseRequests(context: Context) {
        // Coil不需要暂停请求，自动管理
    }

    override fun resumeRequests(context: Context) {
        // Coil不需要恢复请求，自动管理
    }

    companion object {
        private var instance: CoilEngine? = null

        fun createCoilEngine(): CoilEngine {
            if (instance == null) {
                synchronized(CoilEngine::class.java) {
                    if (instance == null) {
                        instance = CoilEngine()
                    }
                }
            }
            return instance!!
        }
    }
}
