package com.araafgamer17.yt.playback

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Rect
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import androidx.media3.common.Player
import androidx.media3.common.VideoSize

object PipUtils {
    const val ACTION_PIP_CONTROL = "com.araafgamer17.yt.action.PIP_CONTROL"
    const val EXTRA_CONTROL_TYPE = "control_type"
    const val CONTROL_PREVIOUS = 1
    const val CONTROL_PLAY_PAUSE = 2
    const val CONTROL_NEXT = 3

    tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
        is ComponentActivity -> this
        is ContextWrapper -> baseContext.findComponentActivity()
        else -> null
    }

    @RequiresApi(Build.VERSION_CODES.O)
    fun buildPipParams(
        context: Context,
        player: Player?,
        isPlaying: Boolean,
        autoEnterEnabled: Boolean,
        sourceRect: Rect?
    ): PictureInPictureParams {
        val builder = PictureInPictureParams.Builder()

        val videoSize = player?.videoSize ?: VideoSize.UNKNOWN
        val aspectRatio = if (videoSize != VideoSize.UNKNOWN && videoSize.width > 0 && videoSize.height > 0) {
            val rawRatio = videoSize.width.toFloat() / videoSize.height.toFloat()
            val clamped = rawRatio.coerceIn(0.45f, 2.35f)
            Rational((clamped * 1000).toInt(), 1000)
        } else {
            Rational(16, 9)
        }
        builder.setAspectRatio(aspectRatio)

        if (sourceRect != null && sourceRect.width() > 0 && sourceRect.height() > 0) {
            builder.setSourceRectHint(sourceRect)
        }

        val actions = buildList {
            add(
                createRemoteAction(
                    context = context,
                    requestCode = CONTROL_PREVIOUS,
                    controlType = CONTROL_PREVIOUS,
                    iconRes = android.R.drawable.ic_media_previous,
                    title = "Previous"
                )
            )
            add(
                createRemoteAction(
                    context = context,
                    requestCode = CONTROL_PLAY_PAUSE,
                    controlType = CONTROL_PLAY_PAUSE,
                    iconRes = if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                    title = if (isPlaying) "Pause" else "Play"
                )
            )
            add(
                createRemoteAction(
                    context = context,
                    requestCode = CONTROL_NEXT,
                    controlType = CONTROL_NEXT,
                    iconRes = android.R.drawable.ic_media_next,
                    title = "Next"
                )
            )
        }
        builder.setActions(actions)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(autoEnterEnabled)
        }

        return builder.build()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun createRemoteAction(
        context: Context,
        requestCode: Int,
        controlType: Int,
        iconRes: Int,
        title: String
    ): RemoteAction {
        val intent = Intent(ACTION_PIP_CONTROL)
            .setPackage(context.packageName)
            .putExtra(EXTRA_CONTROL_TYPE, controlType)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return RemoteAction(
            Icon.createWithResource(context, iconRes),
            title,
            title,
            pendingIntent
        )
    }
}
