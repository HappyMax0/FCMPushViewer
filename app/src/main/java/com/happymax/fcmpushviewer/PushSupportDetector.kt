package com.happymax.fcmpushviewer

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build

data class PushSupportInfo(
    val fcm: Boolean = false,
    val huawei: Boolean = false,
    val miPush: Boolean = false,
    val oppo: Boolean = false,
    val vivo: Boolean = false,
    val honor: Boolean = false,
    val meizu: Boolean = false,
)

internal data class PackagePushInspectionData(
    val receiverNames: Set<String> = emptySet(),
    val serviceNames: Set<String> = emptySet(),
    val activityNames: Set<String> = emptySet(),
    val providerNames: Set<String> = emptySet(),
    val metaDataKeys: Set<String> = emptySet(),
    val permissions: Set<String> = emptySet(),
    val serviceActions: Set<String> = emptySet(),
    val receiverActions: Set<String> = emptySet(),
) {
    val allComponentNames: Set<String>
        get() = receiverNames + serviceNames + activityNames + providerNames
}

object PushSupportDetector {

    private val FCM_RECEIVERS = setOf(
        "com.google.firebase.iid.FirebaseInstanceIdReceiver",
        "com.google.android.gms.measurement.AppMeasurementReceiver",
    )

    private val SERVICE_ACTIONS_TO_QUERY = listOf(
        "com.google.firebase.MESSAGING_EVENT",
        "com.huawei.push.action.MESSAGING_EVENT",
        "com.huawei.push.msg.NOTIFY_MSG",
        "com.huawei.push.msg.PASSBY_MSG",
        "com.heytap.mcs.action.RECEIVE_MCS_MESSAGE",
        "com.coloros.mcs.action.RECEIVE_MCS_MESSAGE",
        "com.heytap.msp.push.RECEIVE_MCS_MESSAGE",
        "com.hihonor.push.action.MESSAGING_EVENT",
    )

    private val RECEIVER_ACTIONS_TO_QUERY = listOf(
        "com.huawei.android.push.intent.REGISTRATION",
        "com.huawei.android.push.intent.RECEIVE",
        "com.huawei.intent.action.PUSH_DELAY_NOTIFY",
        "com.xiaomi.mipush.RECEIVE_MESSAGE",
        "com.xiaomi.mipush.MESSAGE_ARRIVED",
        "com.xiaomi.mipush.ERROR",
        "com.vivo.pushclient.action.RECEIVE",
        "com.meizu.flyme.push.intent.MESSAGE",
        "com.meizu.flyme.push.intent.REGISTER.FEEDBACK",
        "com.meizu.flyme.push.intent.UNREGISTER.FEEDBACK",
        "com.meizu.c2dm.intent.RECEIVE",
    )

    fun isFcmReceiver(receiverName: String?): Boolean {
        return receiverName != null && receiverName in FCM_RECEIVERS
    }

    fun detect(
        context: Context,
        packageName: String,
        fallbackFcmSupport: Boolean = false,
    ): PushSupportInfo {
        val packageManager = context.packageManager
        val packageInfo = getFullPackageInfo(packageManager, packageName)
            ?: return PushSupportInfo(fcm = fallbackFcmSupport)

        val receiverNames = packageInfo.receivers?.mapNotNull { it.name }?.toSet().orEmpty()
        val serviceNames = packageInfo.services?.mapNotNull { it.name }?.toSet().orEmpty()
        val activityNames = packageInfo.activities?.mapNotNull { it.name }?.toSet().orEmpty()
        val providerNames = packageInfo.providers?.mapNotNull { it.name }?.toSet().orEmpty()
        val metaDataKeys = packageInfo.applicationInfo?.metaData?.keySet()?.toSet().orEmpty()
        val requestedPermissions = packageInfo.requestedPermissions?.toSet().orEmpty()
        val declaredPermissions = packageInfo.permissions?.mapNotNull { it.name }?.toSet().orEmpty()

        val matchedServiceActions = SERVICE_ACTIONS_TO_QUERY.filter { action ->
            hasServiceForAction(packageManager, packageName, action)
        }.toSet()

        val matchedReceiverActions = RECEIVER_ACTIONS_TO_QUERY.filter { action ->
            hasReceiverForAction(packageManager, packageName, action)
        }.toSet()

        val data = PackagePushInspectionData(
            receiverNames = receiverNames,
            serviceNames = serviceNames,
            activityNames = activityNames,
            providerNames = providerNames,
            metaDataKeys = metaDataKeys,
            permissions = requestedPermissions + declaredPermissions,
            serviceActions = matchedServiceActions,
            receiverActions = matchedReceiverActions,
        )

        return evaluate(data, fallbackFcmSupport)
    }

    internal fun evaluate(
        data: PackagePushInspectionData,
        fallbackFcmSupport: Boolean = false,
    ): PushSupportInfo {
        val allComponents = data.allComponentNames
        val permissions = data.permissions
        val metaDataKeys = data.metaDataKeys
        val serviceActions = data.serviceActions
        val receiverActions = data.receiverActions

        val fcm = fallbackFcmSupport ||
            data.receiverNames.any { isFcmReceiver(it) } ||
            data.serviceNames.any { it == "com.google.firebase.messaging.FirebaseMessagingService" } ||
            "com.google.firebase.MESSAGING_EVENT" in serviceActions

        val huawei = allComponents.any {
            it.startsWith("com.huawei.hms.push.") ||
                it.startsWith("com.huawei.hms.support.api.push.") ||
                it.startsWith("com.huawei.android.pushagent.")
        } || permissions.any {
            it.endsWith(".permission.PROCESS_PUSH_MSG") ||
                it.endsWith(".permission.PUSH_PROVIDER") ||
                it.endsWith(".permission.PUSH_WRITE_PROVIDER")
        } || "push_kit_auto_init_enabled" in metaDataKeys ||
            "com.huawei.push.action.MESSAGING_EVENT" in serviceActions ||
            "com.huawei.push.msg.NOTIFY_MSG" in serviceActions ||
            "com.huawei.push.msg.PASSBY_MSG" in serviceActions ||
            "com.huawei.android.push.intent.REGISTRATION" in receiverActions ||
            "com.huawei.android.push.intent.RECEIVE" in receiverActions ||
            "com.huawei.intent.action.PUSH_DELAY_NOTIFY" in receiverActions

        val miPush = allComponents.any {
            it.startsWith("com.xiaomi.mipush.") ||
                it.startsWith("com.xiaomi.push.")
        } || permissions.any {
            it.endsWith(".permission.MIPUSH_RECEIVE")
        } || "com.xiaomi.mipush.RECEIVE_MESSAGE" in receiverActions ||
            "com.xiaomi.mipush.MESSAGE_ARRIVED" in receiverActions ||
            "com.xiaomi.mipush.ERROR" in receiverActions

        val oppo = allComponents.any {
            it.startsWith("com.heytap.msp.push.") ||
                it.startsWith("com.heytap.mcs.") ||
                it.startsWith("com.coloros.mcs.push.") ||
                it.startsWith("com.coloros.mcssdk.")
        } || permissions.any {
            it == "com.coloros.mcs.permission.RECIEVE_MCS_MESSAGE" ||
                it == "com.coloros.mcs.permission.RECEIVE_MCS_MESSAGE" ||
                it == "com.heytap.mcs.permission.RECIEVE_MCS_MESSAGE" ||
                it == "com.heytap.mcs.permission.RECEIVE_MCS_MESSAGE" ||
                it == "com.coloros.mcs.permission.SEND_PUSH_MESSAGE" ||
                it == "com.heytap.mcs.permission.SEND_PUSH_MESSAGE"
        } || "com.heytap.mcs.action.RECEIVE_MCS_MESSAGE" in serviceActions ||
            "com.coloros.mcs.action.RECEIVE_MCS_MESSAGE" in serviceActions ||
            "com.heytap.msp.push.RECEIVE_MCS_MESSAGE" in serviceActions

        val vivo = allComponents.any {
            it.startsWith("com.vivo.push.")
        } || "com.vivo.push.app_id" in metaDataKeys ||
            "com.vivo.push.api_key" in metaDataKeys ||
            "com.vivo.pushclient.action.RECEIVE" in receiverActions

        val honor = allComponents.any {
            it.startsWith("com.hihonor.push.")
        } || "com.hihonor.push.app_id" in metaDataKeys ||
            permissions.any { it.contains("hihonor.push") } ||
            "com.hihonor.push.action.MESSAGING_EVENT" in serviceActions

        val meizu = allComponents.any {
            it.startsWith("com.meizu.cloud.pushsdk.")
        } || permissions.any {
            it == "com.meizu.flyme.push.permission.RECEIVE" ||
                it == "com.meizu.c2dm.permission.RECEIVE"
        } || "com.meizu.flyme.push.intent.MESSAGE" in receiverActions ||
            "com.meizu.flyme.push.intent.REGISTER.FEEDBACK" in receiverActions ||
            "com.meizu.flyme.push.intent.UNREGISTER.FEEDBACK" in receiverActions ||
            "com.meizu.c2dm.intent.RECEIVE" in receiverActions

        return PushSupportInfo(
            fcm = fcm,
            huawei = huawei,
            miPush = miPush,
            oppo = oppo,
            vivo = vivo,
            honor = honor,
            meizu = meizu,
        )
    }

    private fun getFullPackageInfo(
        packageManager: PackageManager,
        packageName: String,
    ): PackageInfo? {
        val flags = PackageManager.GET_RECEIVERS or
            PackageManager.GET_SERVICES or
            PackageManager.GET_ACTIVITIES or
            PackageManager.GET_PROVIDERS or
            PackageManager.GET_META_DATA or
            PackageManager.GET_PERMISSIONS or
            PackageManager.MATCH_DISABLED_COMPONENTS or
            PackageManager.MATCH_DISABLED_UNTIL_USED_COMPONENTS
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(flags.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, flags)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun hasServiceForAction(
        packageManager: PackageManager,
        packageName: String,
        action: String,
    ): Boolean {
        val intent = Intent(action).setPackage(packageName)
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentServices(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DISABLED_COMPONENTS.toLong()),
                ).isNotEmpty()
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentServices(
                    intent,
                    PackageManager.MATCH_DISABLED_COMPONENTS,
                ).isNotEmpty()
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun hasReceiverForAction(
        packageManager: PackageManager,
        packageName: String,
        action: String,
    ): Boolean {
        val intent = Intent(action).setPackage(packageName)
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryBroadcastReceivers(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DISABLED_COMPONENTS.toLong()),
                ).isNotEmpty()
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryBroadcastReceivers(
                    intent,
                    PackageManager.MATCH_DISABLED_COMPONENTS,
                ).isNotEmpty()
            }
        } catch (_: Exception) {
            false
        }
    }
}
