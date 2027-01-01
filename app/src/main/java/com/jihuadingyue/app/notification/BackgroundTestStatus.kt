package com.jihuadingyue.app.notification

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal data class BackgroundTestStatus(
    val dueAt: Long,
    val executedAt: Long,
    val result: String
) {
    fun describe(foregroundAt: Long): String {
        val formatter = DateTimeFormatter.ofPattern("MM-dd HH:mm:ss").withZone(ZoneId.systemDefault())
        fun time(value: Long) = formatter.format(Instant.ofEpochMilli(value))
        return buildString {
            append("延时测试 · $result\n预计最早 ${time(dueAt)}")
            if (executedAt > 0) append("\n实际执行 ${time(executedAt)}")
            if (foregroundAt >= dueAt) {
                append("\n本次回到前台 ${time(foregroundAt)}")
                if (executedAt >= foregroundAt) append("\n本次测试在回到前台后才执行")
            }
        }
    }
}
