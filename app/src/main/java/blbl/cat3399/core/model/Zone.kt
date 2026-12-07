package blbl.cat3399.core.model

data class Zone(
    val title: String,
    val rid: Int?, // null => 全站
)

/**
 * 分区页使用的新版 rank rid（1005 等）与老版 tid（1 等）的映射。
 * 新版 rid 用于 ranking/v2 一类接口；newlist 等老接口仍只认 tid。
 */
val RankRidToLegacyTid: Map<Int, Int> =
    mapOf(
        1005 to 1,
        1003 to 3,
        1004 to 129,
        1008 to 4,
        1010 to 36,
        1012 to 188,
        1018 to 234,
        1013 to 223,
        1020 to 211,
        1024 to 217,
        1007 to 119,
        1014 to 155,
        1002 to 5,
        1001 to 181,
    )

val LegacyTidToRankRid: Map<Int, Int> = RankRidToLegacyTid.entries.associate { (rid, tid) -> tid to rid }

fun legacyTidForRankRid(rid: Int): Int = RankRidToLegacyTid[rid] ?: rid
