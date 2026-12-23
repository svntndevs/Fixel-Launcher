package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.example.model.DailyWeatherForecast
import com.example.model.HourlyWeatherSlot
import com.example.model.WeatherForecastState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

data class CityLocationResult(
    val name: String,
    val admin1: String,
    val country: String,
    val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val displayLabel: String
)

data class CustomWeatherLocation(
    val cityLabel: String,
    val latitude: Double,
    val longitude: Double
)

class WeatherRepository {

    companion object {
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36"

        fun wmoCodeToConditionLabel(code: Int): String = when (code) {
            0 -> "Clear"
            1 -> "Mostly clear"
            2 -> "Partly cloudy"
            3 -> "Cloudy"
            45, 48 -> "Foggy"
            51, 53, 55, 56, 57 -> "Drizzle"
            61, 63, 65, 66, 67, 80, 81, 82 -> "Rain"
            71, 73, 75, 77, 85, 86 -> "Snow"
            95, 96, 99 -> "Thunderstorm"
            else -> "Partly cloudy"
        }

        fun formatForecastDayLabel(dateIso: String, index: Int): String {
            if (index == 0) return "Today"
            val parsed = runCatching {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateIso)
            }.getOrNull() ?: return dateIso.takeLast(5)
            return SimpleDateFormat("EEE", Locale.getDefault()).format(parsed)
        }

        private fun formatHourlyLabel(isoTimestamp: String): String {
            val parsed = runCatching {
                SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US).parse(isoTimestamp)
            }.getOrNull() ?: return isoTimestamp.takeLast(5)
            return SimpleDateFormat("h a", Locale.US).format(parsed)
        }

        fun parseOpenMeteoForecastJson(
            jsonText: String,
            locationName: String
        ): WeatherForecastState {
            val root = JSONObject(jsonText)
            val currentObj = root.optJSONObject("current")
            val currentTemp = currentObj?.optDouble("temperature_2m", Double.NaN)
                ?.takeIf { !it.isNaN() }
                ?.roundToInt()
            val currentCode = currentObj?.optInt("weather_code", 0) ?: 0
            val currentTimeStr = currentObj?.optString("time", "").orEmpty()
            val humidity = currentObj?.optDouble("relative_humidity_2m", Double.NaN)
                ?.takeIf { !it.isNaN() }
                ?.roundToInt()
            val windSpeed = currentObj?.optDouble("wind_speed_10m", Double.NaN)
                ?.takeIf { !it.isNaN() }
                ?.roundToInt()

            val dailyObj = root.optJSONObject("daily")
            val dates = dailyObj?.optJSONArray("time")
            val codes = dailyObj?.optJSONArray("weather_code")
            val maxTemps = dailyObj?.optJSONArray("temperature_2m_max")
            val minTemps = dailyObj?.optJSONArray("temperature_2m_min")

            val count = minOf(
                dates?.length() ?: 0,
                codes?.length() ?: 0,
                maxTemps?.length() ?: 0,
                minTemps?.length() ?: 0,
                7
            )
            val daily = ArrayList<DailyWeatherForecast>(count)
            for (i in 0 until count) {
                val dateIso = dates?.optString(i).orEmpty()
                val code = codes?.optInt(i, currentCode) ?: currentCode
                val hi = maxTemps?.optDouble(i, 0.0)?.takeIf { !it.isNaN() }?.roundToInt() ?: 0
                val lo = minTemps?.optDouble(i, 0.0)?.takeIf { !it.isNaN() }?.roundToInt() ?: 0
                daily.add(
                    DailyWeatherForecast(
                        dateIso = dateIso,
                        dayLabel = formatForecastDayLabel(dateIso, i),
                        weatherCode = code,
                        conditionLabel = wmoCodeToConditionLabel(code),
                        tempMaxF = hi,
                        tempMinF = lo
                    )
                )
            }

            val hourlyObj = root.optJSONObject("hourly")
            val hourlyTimes = hourlyObj?.optJSONArray("time")
            val hourlyTemps = hourlyObj?.optJSONArray("temperature_2m")
            val hourlyCodes = hourlyObj?.optJSONArray("weather_code")
            val hourlyPrecip = hourlyObj?.optJSONArray("precipitation_probability")
            val hourlyLen = minOf(
                hourlyTimes?.length() ?: 0,
                hourlyTemps?.length() ?: 0
            )
            val hourlySlots = mutableListOf<HourlyWeatherSlot>()
            var precipNow: Int? = null
            if (hourlyLen > 0) {
                val currentHourPrefix = currentTimeStr.take(13)
                var startIdx = 0
                if (currentHourPrefix.isNotBlank()) {
                    for (i in 0 until hourlyLen) {
                        val t = hourlyTimes?.optString(i).orEmpty()
                        if (t.startsWith(currentHourPrefix)) {
                            startIdx = i
                            break
                        }
                    }
                }
                precipNow = hourlyPrecip?.optInt(startIdx, 0)
                val resolvedNowTemp = currentTemp ?: hourlyTemps?.optDouble(startIdx, 0.0)?.roundToInt() ?: 68
                hourlySlots.add(
                    HourlyWeatherSlot(
                        label = "Now",
                        weatherCode = currentCode,
                        tempF = resolvedNowTemp,
                        precipitationChancePercent = precipNow ?: 0
                    )
                )
                for (step in 1..3) {
                    val idx = startIdx + step * 3
                    if (idx < hourlyLen) {
                        val t = hourlyTimes?.optString(idx).orEmpty()
                        val temp = hourlyTemps?.optDouble(idx, resolvedNowTemp.toDouble())
                            ?.takeIf { !it.isNaN() }
                            ?.roundToInt() ?: resolvedNowTemp
                        val code = hourlyCodes?.optInt(idx, currentCode) ?: currentCode
                        val precip = hourlyPrecip?.optInt(idx, 0) ?: 0
                        hourlySlots.add(
                            HourlyWeatherSlot(
                                label = formatHourlyLabel(t),
                                weatherCode = code,
                                tempF = temp,
                                precipitationChancePercent = precip
                            )
                        )
                    }
                }
            }

            return WeatherForecastState(
                locationName = locationName.ifBlank { "Local Weather" },
                currentTempF = currentTemp ?: daily.firstOrNull()?.tempMaxF,
                currentWeatherCode = currentCode,
                conditionLabel = wmoCodeToConditionLabel(currentCode),
                humidityPercent = humidity,
                windSpeedKmh = windSpeed,
                precipitationChancePercent = precipNow,
                hourlyForecasts = hourlySlots,
                dailyForecasts = daily,
                isLoading = false
            )
        }

        fun parseOpenMeteoGeocodingJson(jsonText: String): List<CityLocationResult> {
            val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return emptyList()
            val results = root.optJSONArray("results") ?: return emptyList()
            val out = ArrayList<CityLocationResult>(results.length())
            val seenLabels = HashSet<String>()
            for (i in 0 until results.length()) {
                val item = results.optJSONObject(i) ?: continue
                val name = item.optString("name", "").trim()
                val lat = item.optDouble("latitude", Double.NaN)
                val lon = item.optDouble("longitude", Double.NaN)
                if (name.isEmpty() || lat.isNaN() || lon.isNaN()) continue
                val admin1 = item.optString("admin1", "").trim()
                val country = item.optString("country", "").trim()
                val countryCode = item.optString("country_code", "").trim()
                val secondary = when {
                    countryCode.equals("US", ignoreCase = true) && admin1.isNotEmpty() ->
                        usStateAbbreviationOrName(admin1)
                    admin1.isNotEmpty() && !admin1.equals(name, ignoreCase = true) ->
                        if (countryCode.isNotEmpty()) "$admin1, $countryCode" else admin1
                    countryCode.isNotEmpty() -> countryCode
                    else -> country
                }
                val displayLabel = if (secondary.isNotBlank()) "$name, $secondary" else name
                if (seenLabels.add(displayLabel.lowercase(Locale.US))) {
                    out.add(
                        CityLocationResult(
                            name = name,
                            admin1 = admin1,
                            country = country,
                            countryCode = countryCode,
                            latitude = lat,
                            longitude = lon,
                            displayLabel = displayLabel
                        )
                    )
                }
            }
            return out
        }

        private fun usStateAbbreviationOrName(stateName: String): String =
            US_STATE_CODES[stateName.trim().lowercase(Locale.US)] ?: stateName

        private val US_STATE_CODES = mapOf(
            "alabama" to "AL", "alaska" to "AK", "arizona" to "AZ", "arkansas" to "AR",
            "california" to "CA", "colorado" to "CO", "connecticut" to "CT", "delaware" to "DE",
            "district of columbia" to "DC", "florida" to "FL", "georgia" to "GA", "hawaii" to "HI",
            "idaho" to "ID", "illinois" to "IL", "indiana" to "IN", "iowa" to "IA",
            "kansas" to "KS", "kentucky" to "KY", "louisiana" to "LA", "maine" to "ME",
            "maryland" to "MD", "massachusetts" to "MA", "michigan" to "MI", "minnesota" to "MN",
            "mississippi" to "MS", "missouri" to "MO", "montana" to "MT", "nebraska" to "NE",
            "nevada" to "NV", "new hampshire" to "NH", "new jersey" to "NJ", "new mexico" to "NM",
            "new york" to "NY", "north carolina" to "NC", "north dakota" to "ND", "ohio" to "OH",
            "oklahoma" to "OK", "oregon" to "OR", "pennsylvania" to "PA", "rhode island" to "RI",
            "south carolina" to "SC", "south dakota" to "SD", "tennessee" to "TN", "texas" to "TX",
            "utah" to "UT", "vermont" to "VT", "virginia" to "VA", "washington" to "WA",
            "west virginia" to "WV", "wisconsin" to "WI", "wyoming" to "WY"
        )
    }

    private data class ResolvedCoords(
        val latitude: Double,
        val longitude: Double,
        val label: String
    )

    suspend fun searchCities(query: String): List<CityLocationResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val endpoint = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=8&language=en&format=json"
        runCatching {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5_000
                readTimeout = 5_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            val body = if (code in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                ""
            }
            conn.disconnect()
            if (body.isNotBlank()) parseOpenMeteoGeocodingJson(body) else emptyList()
        }.getOrDefault(emptyList())
    }

    suspend fun fetchSevenDayWeather(
        context: Context,
        customLocation: CustomWeatherLocation? = null
    ): WeatherForecastState = withContext(Dispatchers.IO) {
        val coords = if (customLocation != null) {
            ResolvedCoords(
                latitude = customLocation.latitude,
                longitude = customLocation.longitude,
                label = customLocation.cityLabel
            )
        } else {
            resolveCoordinates(context)
        }
        val endpoint = String.format(
            Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code,relative_humidity_2m,wind_speed_10m&hourly=temperature_2m,weather_code,precipitation_probability&daily=weather_code,temperature_2m_max,temperature_2m_min&temperature_unit=fahrenheit&wind_speed_unit=kmh&timezone=auto&forecast_days=7",
            coords.latitude,
            coords.longitude
        )

        runCatching {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 6_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            val body = if (code in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                ""
            }
            conn.disconnect()
            if (body.isNotBlank()) {
                parseOpenMeteoForecastJson(body, coords.label)
            } else {
                WeatherForecastState(locationName = coords.label, isLoading = false)
            }
        }.getOrElse {
            WeatherForecastState(locationName = coords.label, isLoading = false)
        }
    }

    @SuppressLint("MissingPermission")
    private fun resolveCoordinates(context: Context): ResolvedCoords {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            val bestLoc: Location? = listOf(
                LocationManager.NETWORK_PROVIDER,
                LocationManager.GPS_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            ).mapNotNull { provider ->
                runCatching { lm?.getLastKnownLocation(provider) }.getOrNull()
            }.maxByOrNull { it.time }

            if (bestLoc != null) {
                val cityLabel = resolveCityFromGeocoder(context, bestLoc.latitude, bestLoc.longitude)
                    ?: "Local Weather"
                return ResolvedCoords(bestLoc.latitude, bestLoc.longitude, cityLabel)
            }
        }

        // Fallback 2: IP geolocation (free HTTPS JSON, no permission prompt)
        val ipGeo = runCatching {
            val conn = (URL("https://ipwho.is/").openConnection() as HttpURLConnection).apply {
                connectTimeout = 3_500
                readTimeout = 3_500
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
            }
            val ok = conn.responseCode in 200..299
            val text = if (ok) conn.inputStream.bufferedReader().use { it.readText() } else ""
            conn.disconnect()
            if (text.isNotBlank()) {
                val obj = JSONObject(text)
                if (obj.optBoolean("success", false)) {
                    val lat = obj.optDouble("latitude", Double.NaN)
                    val lon = obj.optDouble("longitude", Double.NaN)
                    val city = obj.optString("city").takeIf { it.isNotBlank() }
                    val region = obj.optString("region_code").takeIf { it.isNotBlank() }
                    val label = listOfNotNull(city, region).joinToString(", ").ifBlank { "Local Weather" }
                    if (!lat.isNaN() && !lon.isNaN()) {
                        ResolvedCoords(lat, lon, label)
                    } else null
                } else null
            } else null
        }.getOrNull()
        if (ipGeo != null) return ipGeo

        return timezoneFallbackCoords()
    }

    @Suppress("DEPRECATION")
    private fun resolveCityFromGeocoder(context: Context, lat: Double, lon: Double): String? {
        return runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addr = geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
            val city = addr?.locality ?: addr?.subAdminArea
            val region = addr?.adminArea
            listOfNotNull(city, region).joinToString(", ").takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun timezoneFallbackCoords(): ResolvedCoords {
        val tzId = TimeZone.getDefault().id
        return when {
            tzId.contains("Los_Angeles", ignoreCase = true) ||
                tzId.contains("Pacific", ignoreCase = true) ->
                ResolvedCoords(37.7749, -122.4194, "San Francisco")
            tzId.contains("Chicago", ignoreCase = true) ||
                tzId.contains("Central", ignoreCase = true) ->
                ResolvedCoords(41.8781, -87.6298, "Chicago")
            tzId.contains("Denver", ignoreCase = true) ||
                tzId.contains("Mountain", ignoreCase = true) ->
                ResolvedCoords(39.7392, -104.9903, "Denver")
            tzId.contains("London", ignoreCase = true) ->
                ResolvedCoords(51.5072, -0.1276, "London")
            tzId.contains("Tokyo", ignoreCase = true) ->
                ResolvedCoords(35.6762, 139.6503, "Tokyo")
            tzId.contains("Sydney", ignoreCase = true) ->
                ResolvedCoords(-33.8688, 151.2093, "Sydney")
            else ->
                ResolvedCoords(40.7128, -74.0060, "New York")
        }
    }
}
