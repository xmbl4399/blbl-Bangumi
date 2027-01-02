package blbl.cat3399.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class CollectionTitleTest {
    @Test
    fun addsKindPrefixWhenTitleHasNoPrefix() {
        assertEquals("合集：第九卷", collectionDisplayTitle("合集", "第九卷"))
        assertEquals("系列：旅行日记", collectionDisplayTitle("系列", "旅行日记"))
    }

    @Test
    fun doesNotDuplicatePrefixAlreadyInTitle() {
        assertEquals("合集·第九卷", collectionDisplayTitle("合集", "合集·第九卷"))
        assertEquals("系列：旅行日记", collectionDisplayTitle("系列", "系列：旅行日记"))
        assertEquals("合集：某个合集", collectionDisplayTitle("合集", "某个合集"))
    }

    @Test
    fun appendsPositiveTotalCount() {
        assertEquals("合集：第九卷（17）", collectionDisplayTitle("合集", "第九卷", totalCount = 17))
        assertEquals("合集·第九卷（17）", collectionDisplayTitle("合集", "合集·第九卷", totalCount = 17))
    }

    @Test
    fun omitsNonPositiveTotalCount() {
        assertEquals("合集：第九卷", collectionDisplayTitle("合集", "第九卷", totalCount = 0))
        assertEquals("合集：第九卷", collectionDisplayTitle("合集", "第九卷", totalCount = null))
    }

    @Test
    fun blankTitleFallsBackToPrefix() {
        assertEquals("合集", collectionDisplayTitle("合集", "  "))
        assertEquals("合集（5）", collectionDisplayTitle("合集", "", totalCount = 5))
    }
}
