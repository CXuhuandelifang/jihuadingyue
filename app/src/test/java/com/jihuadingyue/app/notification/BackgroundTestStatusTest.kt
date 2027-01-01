package com.jihuadingyue.app.notification

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackgroundTestStatusTest {
    @Test fun queuedWorkIsNotReportedAsExecuted() {
        val text = BackgroundTestStatus(1000L, 0L, "已排队").describe(2000L)
        assertTrue(text.contains("已排队"))
        assertFalse(text.contains("实际执行"))
        assertFalse(text.contains("才执行"))
    }

    @Test fun reopeningAfterTheTestDoesNotClaimItTriggeredTheTest() {
        val status = BackgroundTestStatus(1000L, 2000L, "已向系统提交通知")
        assertFalse(status.describe(3000L).contains("才执行"))
        assertFalse(status.describe(500L).contains("才执行"))
        assertTrue(status.describe(1500L).contains("才执行"))
    }

    @Test fun blockedChannelIsDifferentFromAnUnscheduledJob() {
        val text = BackgroundTestStatus(1000L, 2000L, "续费通知渠道已关闭").describe(3000L)
        assertTrue(text.contains("实际执行"))
        assertTrue(text.contains("渠道已关闭"))
        assertFalse(text.contains("提交通知"))
    }
}
