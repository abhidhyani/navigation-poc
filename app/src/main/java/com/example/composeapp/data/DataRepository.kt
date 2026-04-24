package com.example.composeapp.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

data class Location(val name: String, val lat: Double, val lon: Double)

data class WeatherLocation(
    val location: Location,
    val weather: CurrentWeather?
)

interface DataRepository {
    val data: Flow<List<WeatherLocation>>
}

class DefaultDataRepository : DataRepository {
    private val client = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true }

    private val locations = listOf(
        Location("New York", 40.713, -74.006),
        Location("Los Angeles", 34.052, -118.243),
        Location("Chicago", 41.878, -87.629),
        Location("Houston", 29.760, -95.369),
        Location("Phoenix", 33.448, -112.074)
    )

    override val data: Flow<List<WeatherLocation>> = flow {
        // Emit initial loading state with null weather
        emit(locations.map { WeatherLocation(it, null) })

        val results = withContext(Dispatchers.IO) {
            locations.map { location ->
                async {
                    val weather = fetchWeather(location.lat, location.lon)
                    WeatherLocation(location, weather)
                }
            }.awaitAll()
        }

        emit(results)
    }.flowOn(Dispatchers.IO)

    private fun fetchWeather(lat: Double, lon: Double): CurrentWeather? {
        val url = "https://api.foxweather.com/aggregate?units=imperial&latlong=${lat}%2C${lon}"
        val request = Request.Builder()
            .url(url)
            .header("Host", "api.foxweather.com")
            .header("platform", "android")
            .header("version", "1.0.1")
            .header("rain-token", "85801698-a900-11eb-bcbc-0242ac130002")
            .header("user-agent", "okhttp/5.1.0")
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string() ?: return null
                val weatherResponse = json.decodeFromString<WeatherResponse>(body)
                weatherResponse.data.current
            }
        } catch (e: IOException) {
            e.printStackTrace()
            null
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
