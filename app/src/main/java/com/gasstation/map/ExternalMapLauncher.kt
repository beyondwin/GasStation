package com.gasstation.map

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.net.toUri
import com.gasstation.core.model.MapProvider
import com.gasstation.domain.station.model.MapLaunchOutcome
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

data class ExternalMapRequest(
    val stationId: String,
    val provider: MapProvider,
    val stationName: String,
    val originLatitude: Double?,
    val originLongitude: Double?,
    val latitude: Double,
    val longitude: Double,
)

fun interface ExternalMapLauncher {
    fun open(request: ExternalMapRequest): MapLaunchOutcome
}

/** Demo sample stations have invented prices, so the app explains that instead of opening a map. */
internal fun ExternalMapLauncher.openUnlessSample(request: ExternalMapRequest): MapLaunchOutcome =
    if (request.stationId in SAMPLE_STATION_IDS) MapLaunchOutcome.DemoNotice else open(request)

@Singleton
class IntentExternalMapLauncher @Inject constructor(@param:ApplicationContext private val context: Context) : ExternalMapLauncher {
    override fun open(request: ExternalMapRequest): MapLaunchOutcome {
        val target = request.target(applicationId = context.packageName)
        val routeIntent = Intent(
            Intent.ACTION_VIEW,
            target.routeUri.toUri(),
        )
            .setPackage(target.packageName)
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (isInstalled(target.packageName) && startActivity(routeIntent)) {
            return MapLaunchOutcome.Opened
        }

        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            "market://details?id=${target.packageName}".toUri(),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (startActivity(marketIntent)) {
            return MapLaunchOutcome.StoreOpened
        }

        val httpsStoreIntent = Intent(
            Intent.ACTION_VIEW,
            "https://play.google.com/store/apps/details?id=${target.packageName}".toUri(),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (startActivity(httpsStoreIntent)) {
            MapLaunchOutcome.StoreOpened
        } else {
            MapLaunchOutcome.Failed
        }
    }

    private fun isInstalled(packageName: String): Boolean = try {
        context.packageManager.getPackageInfo(packageName, PackageManager.GET_ACTIVITIES)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    private fun startActivity(intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

internal data class ExternalMapTarget(val packageName: String, val routeUri: String)

internal fun ExternalMapRequest.target(applicationId: String): ExternalMapTarget {
    val encodedName = URLEncoder.encode(stationName, Charsets.UTF_8.name())
    val packageName = when (provider) {
        MapProvider.TMAP -> "com.skt.tmap.ku"
        MapProvider.KAKAO_MAP -> "net.daum.android.map"
        MapProvider.NAVER_MAP -> "com.nhn.android.nmap"
    }
    val routeUri = when (provider) {
        MapProvider.TMAP ->
            "tmap://route?goalx=$longitude&goaly=$latitude&goalname=$encodedName&reqCoordType=KTM&resCoordType=WGS84"

        MapProvider.KAKAO_MAP -> buildList {
            originLatitude?.let { startLatitude ->
                originLongitude?.let { startLongitude ->
                    add("sp=$startLatitude,$startLongitude")
                }
            }
            add("ep=$latitude,$longitude")
            add("ename=$encodedName")
            add("by=car")
        }.joinToString(
            separator = "&",
            prefix = "kakaomap://route?",
        )

        MapProvider.NAVER_MAP ->
            "nmap://route/car?dlat=$latitude&dlng=$longitude&dname=$encodedName&appname=$applicationId"
    }
    return ExternalMapTarget(packageName = packageName, routeUri = routeUri)
}
