package blbl.cat3399.feature.player

import blbl.cat3399.core.api.video.VideoDetailStat
import blbl.cat3399.core.api.video.VideoUgcSeason
import blbl.cat3399.core.api.video.VideoUgcSeasonEpisode
import blbl.cat3399.core.api.video.VideoUgcSeasonSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayerPlaylistSupportTest {
    private fun episode(index: Int): VideoUgcSeasonEpisode =
        VideoUgcSeasonEpisode(
            bvid = "BVep$index",
            cid = 1000L + index,
            aid = 2000L + index,
            title = "第${index}集",
            coverUrl = "https://example.invalid/$index.jpg",
            durationSec = 600 + index,
            owner = null,
            stat = VideoDetailStat(view = 10L * index, danmaku = 1L, reply = null, like = null, coin = null, favorite = null),
            pubDateSec = 1700000000L + index,
        )

    private fun season(title: String?): VideoUgcSeason =
        VideoUgcSeason(
            id = 8582359L,
            title = title,
            epCount = 3,
            ownerMid = 181699543L,
            sections = listOf(VideoUgcSeasonSection(episodes = listOf(episode(1), episode(2), episode(3)))),
        )

    @Test
    fun parseUgcSeasonPlaylistBuildsItemsAndCardsInOrder() {
        val parsed = parseUgcSeasonPlaylistFromDetailWithUiCards(season("24分钟合集"))

        assertEquals(3, parsed.items.size)
        assertEquals(3, parsed.uiCards.size)
        assertEquals(listOf("BVep1", "BVep2", "BVep3"), parsed.items.map { it.bvid })
        assertEquals(listOf(1001L, 1002L, 1003L), parsed.items.map { it.cid })
        assertEquals(listOf("第1集", "第2集", "第3集"), parsed.uiCards.map { it.title })
        assertEquals(2002L, parsed.items[1].aid)
        assertEquals(20L, parsed.uiCards[1].view)
    }

    @Test
    fun parseUgcSeasonPlaylistSkipsBlankBvidAndHandlesBlankTitle() {
        val broken = episode(9).copy(bvid = "  ", title = "  ")
        val season =
            season(" ").copy(
                sections = listOf(VideoUgcSeasonSection(episodes = listOf(episode(1), broken))),
            )

        val parsed = parseUgcSeasonPlaylistFromDetailWithUiCards(season)

        assertEquals(listOf("BVep1"), parsed.items.map { it.bvid })
        assertEquals(listOf("第1集"), parsed.uiCards.map { it.title })
    }

    @Test
    fun formatUgcSeasonPartsTitleAddsPrefixOnce() {
        assertEquals("合集：第九卷", formatUgcSeasonPartsTitle(season("第九卷")))
        assertEquals("合集·第九卷", formatUgcSeasonPartsTitle(season("合集·第九卷")))
        assertNull(formatUgcSeasonPartsTitle(season("   ")))
        assertNull(formatUgcSeasonPartsTitle(season(null)))
    }
}
