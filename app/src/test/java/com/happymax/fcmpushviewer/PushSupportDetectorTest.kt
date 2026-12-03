package com.happymax.fcmpushviewer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PushSupportDetectorTest {

    @Test
    fun evaluate_emptyPackage_allFalse() {
        val result = PushSupportDetector.evaluate(PackagePushInspectionData())
        assertEquals(PushSupportInfo(), result)
    }

    @Test
    fun evaluate_detectsFcm() {
        val result = PushSupportDetector.evaluate(
            PackagePushInspectionData(
                receiverNames = setOf("com.google.firebase.iid.FirebaseInstanceIdReceiver"),
            ),
        )
        assertTrue(result.fcm)
        assertFalse(result.huawei)
        assertFalse(result.miPush)
        assertFalse(result.oppo)
        assertFalse(result.vivo)
        assertFalse(result.honor)
        assertFalse(result.meizu)
    }

    @Test
    fun evaluate_detectsHuaweiPush() {
        val byService = PushSupportDetector.evaluate(
            PackagePushInspectionData(
                serviceNames = setOf("com.huawei.hms.support.api.push.service.HmsMsgService"),
            ),
        )
        assertTrue(byService.huawei)

        val byPermission = PushSupportDetector.evaluate(
            PackagePushInspectionData(
                permissions = setOf("com.example.app.permission.PROCESS_PUSH_MSG"),
            ),
        )
        assertTrue(byPermission.huawei)
    }

    @Test
    fun evaluate_detectsMiPush() {
        val byService = PushSupportDetector.evaluate(
            PackagePushInspectionData(
                serviceNames = setOf("com.xiaomi.push.service.XMPushService"),
            ),
        )
        assertTrue(byService.miPush)

        val byPermission = PushSupportDetector.evaluate(
            PackagePushInspectionData(
                permissions = setOf("com.example.app.permission.MIPUSH_RECEIVE"),
            ),
        )
        assertTrue(byPermission.miPush)
    }

    @Test
    fun evaluate_detectsOppoPush() {
        val byService = PushSupportDetector.evaluate(
            PackagePushInspectionData(
                serviceNames = setOf("com.heytap.msp.push.service.DataMessageCallbackService"),
            ),
        )
        assertTrue(byService.oppo)

        val byPermission = PushSupportDetector.evaluate(
            PackagePushInspectionData(
                permissions = setOf("com.coloros.mcs.permission.RECIEVE_MCS_MESSAGE"),
            ),
        )
        assertTrue(byPermission.oppo)
    }

    @Test
    fun evaluate_detectsVivoPush() {
        val byService = PushSupportDetector.evaluate(
            PackagePushInspectionData(
                serviceNames = setOf("com.vivo.push.sdk.service.CommandClientService"),
            ),
        )
        assertTrue(byService.vivo)

        val byMetaData = PushSupportDetector.evaluate(
            PackagePushInspectionData(
                metaDataKeys = setOf("com.vivo.push.app_id"),
            ),
        )
        assertTrue(byMetaData.vivo)
    }

    @Test
    fun evaluate_detectsHonorPush() {
        val byMetaData = PushSupportDetector.evaluate(
            PackagePushInspectionData(
                metaDataKeys = setOf("com.hihonor.push.app_id"),
            ),
        )
        assertTrue(byMetaData.honor)

        val byAction = PushSupportDetector.evaluate(
            PackagePushInspectionData(
                serviceActions = setOf("com.hihonor.push.action.MESSAGING_EVENT"),
            ),
        )
        assertTrue(byAction.honor)
    }

    @Test
    fun evaluate_detectsMeizuPush() {
        val byService = PushSupportDetector.evaluate(
            PackagePushInspectionData(
                serviceNames = setOf("com.meizu.cloud.pushsdk.NotificationService"),
            ),
        )
        assertTrue(byService.meizu)

        val byPermission = PushSupportDetector.evaluate(
            PackagePushInspectionData(
                permissions = setOf("com.meizu.flyme.push.permission.RECEIVE"),
            ),
        )
        assertTrue(byPermission.meizu)
    }

    @Test
    fun evaluate_detectsAllChannelsTogether() {
        val result = PushSupportDetector.evaluate(
            PackagePushInspectionData(
                receiverNames = setOf("com.google.firebase.iid.FirebaseInstanceIdReceiver"),
                serviceNames = setOf(
                    "com.huawei.hms.support.api.push.service.HmsMsgService",
                    "com.xiaomi.push.service.XMPushService",
                    "com.heytap.msp.push.service.DataMessageCallbackService",
                    "com.vivo.push.sdk.service.CommandClientService",
                    "com.hihonor.push.sdk.HonorMessageService",
                    "com.meizu.cloud.pushsdk.NotificationService",
                ),
            ),
        )
        assertEquals(
            PushSupportInfo(
                fcm = true,
                huawei = true,
                miPush = true,
                oppo = true,
                vivo = true,
                honor = true,
                meizu = true,
            ),
            result,
        )
    }
}
