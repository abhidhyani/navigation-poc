package com.example.composeapp.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WeatherResponse(
    val data: WeatherData
)

@Serializable
data class WeatherData(
    val current: CurrentWeather,
    val hourly: List<HourlyWeather>? = null
)

@Serializable
data class CurrentWeather(
    val datetime: String,
    val temperature: Temperature,
    val phrase: String,
    @SerialName("is_day") val isDay: Boolean,
    val humidity: Int,
    val wind: Wind
)

@Serializable
data class HourlyWeather(
    val datetime: String,
    val temperature: Temperature,
    val phrase: String,
    @SerialName("is_day") val isDay: Boolean,
    val humidity: Int,
    val wind: Wind
)

@Serializable
data class Temperature(
    val value: Double,
    @SerialName("feels_like") val feelsLike: Double? = null,
    val unit: String
)

@Serializable
data class Wind(
    val speed: Double,
    val unit: String,
    val direction: String
)


/*

1) Confirm existing map sdk has marker or not..
2) If not, then we can use google map sdk for marker and map display.
3) POC integrate in Fox Weather app..

 */