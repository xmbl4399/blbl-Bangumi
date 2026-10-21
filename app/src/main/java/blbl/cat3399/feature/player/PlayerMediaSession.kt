@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package blbl.cat3399.feature.player

import android.content.Context
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession

/**
 * 播放页内媒体会话：把播放页的 ExoPlayer 发布给系统媒体框架。
 *
 * 作用范围仅限「系统媒体控制」这一层：系统媒体中心/通知栏媒体卡片、蓝牙耳机与车机的
 * 媒体键、语音助手的播放暂停指令，都会通过这个会话路由到当前播放器。它不提供后台
 * 播放能力，也不改变播放页本身的焦点与按键逻辑。
 *
 * ExoPlayer 是单窗口播放、默认没有相邻条目，SEEK_TO_NEXT / SEEK_TO_PREVIOUS 这两个
 * 命令默认不可用。这里用 [ForwardingPlayer] 把命令补上并拦截：
 * - next 交回播放页执行它自己的连播逻辑（[onSeekToNext]）；
 * - previous 交回播放页决定（[onSeekToPrevious]），不让它落到 ExoPlayer 的默认行为。
 *
 * 生命周期跟随播放页：页面销毁时必须 [release]，且要先于 engine.release()，
 * 否则会话会持有已释放的播放器。
 */
internal class PlayerMediaSession(
    context: Context,
    player: ExoPlayer,
    private val onSeekToNext: () -> Unit,
    private val onSeekToPrevious: () -> Unit,
) {
    private val mediaSession: MediaSession

    private val forwardingPlayer: Player =
        object : ForwardingPlayer(player) {
            override fun getAvailableCommands(): Player.Commands {
                return Player.Commands.Builder()
                    .addAll(super.getAvailableCommands())
                    .add(Player.COMMAND_SEEK_TO_NEXT)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                    .build()
            }

            override fun seekToNext() {
                onSeekToNext()
            }

            override fun seekToPrevious() {
                onSeekToPrevious()
            }
        }

    init {
        mediaSession = MediaSession.Builder(context, forwardingPlayer).build()
    }

    fun release() {
        mediaSession.release()
    }
}
