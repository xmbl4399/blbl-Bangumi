package blbl.cat3399.core.model

import java.util.Calendar

/**
 * 星期枚举（对应 Bangumi 周历接口 GET /calendar 的 weekday.id，1=周一 … 7=周日）。
 *
 * 与 [Calendar.DAY_OF_WEEK]（1=周日 … 7=周六）不同，这边采用 ISO 编号，便于直接做模运算。
 */
enum class BangumiWeekday(
    val id: Int,
    val cn: String,
    val shortCn: String,
) {
    MONDAY(1, "星期一", "周一"),
    TUESDAY(2, "星期二", "周二"),
    WEDNESDAY(3, "星期三", "周三"),
    THURSDAY(4, "星期四", "周四"),
    FRIDAY(5, "星期五", "周五"),
    SATURDAY(6, "星期六", "周六"),
    SUNDAY(7, "星期日", "周日"),
    ;

    companion object {
        /** 从接口 weekday.id 解析；未知值回退到周一。 */
        fun fromId(id: Int): BangumiWeekday = entries.firstOrNull { it.id == id } ?: MONDAY

        /** Calendar.DAY_OF_WEEK(1=周日 … 7=周六)转 ISO 编号星期。 */
        fun fromCalendarDayOfWeek(calendarDayOfWeek: Int): BangumiWeekday =
            fromId(if (calendarDayOfWeek == Calendar.SUNDAY) 7 else calendarDayOfWeek - 1)

        /** 本地时区的今天是星期几。 */
        fun today(): BangumiWeekday = fromCalendarDayOfWeek(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))

        /** 周历分组标题，形如「周三 · 今天 · 12部」。 */
        fun weeklyGroupTitle(weekday: BangumiWeekday, isToday: Boolean, itemCount: Int): String =
            buildString {
                append(weekday.shortCn)
                if (isToday) append(" · 今天")
                append(" · ").append(itemCount).append("部")
            }

        /**
         * 按「今天 → 往前回溯」排出 7 天的展示顺序。
         *
         * 例：今天周三 → 周三、周二、周一、周日、周六、周五、周四。
         * 用循环减法保证今天为周一时跨周回绕（周一、周日、周六…），而不是把周日落到末尾。
         */
        fun orderFrom(today: BangumiWeekday): List<BangumiWeekday> =
            (0 until 7).map { offset ->
                fromId(((today.id - 1 - offset) % 7 + 7) % 7 + 1)
            }
    }
}

/**
 * Bangumi (bgm.tv) 番剧数据模型。
 *
 * 同一个分组模型同时承载两种视图：
 * - 年份视图（GET /v0/subjects）：weekdayId = 月份 1~12，weekdayCn = 年份标题；
 * - 周历新番表（GET /calendar）：weekdayId = 星期 1~7，weekdayCn = 周几，isToday 标记今天。
 */
data class BangumiCalendarDay(
    /** 分组 id；统一列表视图时为 0；周历视图时为星期编号 1~7 */
    val weekdayId: Int,
    /** 分组标题(如 "26夏"、"星期一") */
    val weekdayCn: String,
    val items: List<BangumiCalendarItem>,
    /** 自定义 header 文案(如 "2026 年 12 部"、"周三 · 今天 · 12部")，为空则用默认统计 */
    val headerTextOverride: String? = null,
    /** 周历视图：该分组是否为「今天」，用于 header 高亮 */
    val isToday: Boolean = false,
)

data class BangumiCalendarItem(
    /** Bangumi 条目 id */
    val id: Long,
    /** 原始标题(通常为日文) */
    val name: String,
    /** 中文译名,可能为空 */
    val nameCn: String,
    val coverUrl: String?,
    /** 放送日期 yyyy-MM-dd */
    val airDate: String?,
    /** 评分,无评分时为 null */
    val score: Double?,
    /** 排名,无排名时为 null */
    val rank: Int?,
    val summary: String?,
    /** 流派标签(已按常见番剧分类白名单过滤,最多 2 个) */
    val tags: List<String>,
    /** 元标签(meta_tags 原始数组,含地区词 日本/欧美/美国/中国/华语/香港/台湾 等,用于地区筛选) */
    val metaTags: List<String> = emptyList(),
    /** 总话数(eps,Bangumi 无"已播话数"概念) */
    val totalEpisodes: Int?,
    /** 已放送话数(当季由 /v0/episodes 按 airdate 计算,每日刷新;历史季度为 null) */
    val airedEpisodes: Int?,
) {
    /** 分集信息文案:有进度显示 "6/12集",仅总话数显示 "12集" */
    val episodeText: String?
        get() {
            val total = totalEpisodes ?: return null
            val aired = airedEpisodes
            return if (aired != null && aired > 0 && aired < total) "${aired}/${total}集" else "${total}集"
        }

    /** 用于 B站搜索的名称:优先中文译名,无则用原始标题 */
    val searchKeyword: String
        get() = nameCn.trim().takeIf { it.isNotEmpty() } ?: name.trim()
}
