package blbl.cat3399.core.model

private val COLLECTION_TITLE_PREFIXES = listOf("合集", "系列")

/**
 * 格式化 UP 主页「合集 / 系列」分段标题，避免重复前缀。
 *
 * 接口的 meta.name 本身可能就是「合集·第九卷」「系列·xxx」这类带前缀的名字，
 * 直接拼「合集：」会显示成「合集：合集·第九卷」。规则：
 * - 标题以「合集」或「系列」开头时原样使用，否则补「${kindPrefix}：」；
 * - [totalCount] > 0 时追加「（N）」；
 * - 标题为空时仅显示前缀。
 */
fun collectionDisplayTitle(
    kindPrefix: String,
    title: String,
    totalCount: Int? = null,
): String {
    val prefix = kindPrefix.trim()
    val safeTitle = title.trim()
    val body =
        when {
            safeTitle.isEmpty() -> prefix
            prefix.isEmpty() -> safeTitle
            COLLECTION_TITLE_PREFIXES.any { safeTitle.startsWith(it) } -> safeTitle
            else -> "$prefix：$safeTitle"
        }
    return if (totalCount != null && totalCount > 0) "$body（$totalCount）" else body
}
