package com.xuan.app

/** Shared readable chart text for built-in chat and external AI; internal metadata is never included. */
internal fun readableChartText(
    record: SavedChart,
    includeOwnerAndQuestion: Boolean = true,
    ziweiView: ZiweiViewState? = null,
): String = when (record.result.type) {
    "liuyao" -> LiuyaoExport.text(record, includeQuestion = includeOwnerAndQuestion)
    "bazi" -> BaziExport.text(record, includeName = includeOwnerAndQuestion)
    "ziwei" -> ZiweiText.text(record, view = ziweiView, includeName = includeOwnerAndQuestion)
    "qimen" -> QimenText.text(record, includeQuestion = includeOwnerAndQuestion)
    else -> record.result.asText()
}
