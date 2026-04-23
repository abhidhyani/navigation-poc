package com.example.composeapp.ui.main

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Context
import android.location.Geocoder
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.*
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import android.location.Location
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.delay
import java.net.URLEncoder

suspend fun fetchSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
    if (query.length < 3) return@withContext emptyList()
    try {
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val urlString = "https://nominatim.openstreetmap.org/search?q=$encodedQuery&format=json&limit=5"
        val url = URL(urlString)
        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.setRequestProperty("User-Agent", "NavigationDemoApp/1.0")
        
        if (connection.responseCode == HttpURLConnection.HTTP_OK) {
            val reader = BufferedReader(InputStreamReader(connection.inputStream))
            val response = StringBuilder()
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                response.append(line)
            }
            reader.close()
            
            val jsonArray = org.json.JSONArray(response.toString())
            val suggestions = mutableListOf<String>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val displayName = obj.optString("display_name")
                if (displayName.isNotEmpty()) {
                    suggestions.add(displayName)
                }
            }
            return@withContext suggestions
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
    return@withContext emptyList()
}
val PinkPrimary = Color(0xFFFB4B8B)
val GrayBackground = Color(0xFFF3F4F6)
val GrayText = Color(0xFF9CA3AF)
val GrayIcon = Color(0xFFB0B0B0)

data class WeatherCheckpoint(
    val location: LatLng,
    val temp: Int,
    val time: String,
    val icon: ImageVector,
    val isSunny: Boolean = false
)

fun distanceBetween(p1: LatLng, p2: LatLng): Float {
    val results = FloatArray(1)
    Location.distanceBetween(p1.latitude, p1.longitude, p2.latitude, p2.longitude, results)
    return results[0]
}

fun calculateCheckpoints(route: List<LatLng>, numberOfMarkers: Int): List<WeatherCheckpoint> {
    if (route.size < 2 || numberOfMarkers <= 0) return emptyList()

    val distances = mutableListOf<Float>()
    var totalDistance = 0f
    for (i in 0 until route.size - 1) {
        val d = distanceBetween(route[i], route[i + 1])
        distances.add(d)
        totalDistance += d
    }

    val interval = totalDistance / (numberOfMarkers + 1)
    val checkpoints = mutableListOf<WeatherCheckpoint>()
    
    val icons = listOf(Icons.Default.WbSunny, Icons.Default.Cloud, Icons.Default.WaterDrop)
    
    for (i in 1..numberOfMarkers) {
        val targetDistance = interval * i
        var accumulated = 0f
        
        for (j in 0 until route.size - 1) {
            val d = distances[j]
            if (accumulated + d >= targetDistance) {
                val fraction = if (d > 0) (targetDistance - accumulated) / d else 0f
                val p1 = route[j]
                val p2 = route[j+1]
                
                val lat = p1.latitude + (p2.latitude - p1.latitude) * fraction
                val lng = p1.longitude + (p2.longitude - p1.longitude) * fraction
                
                val icon = icons[i % icons.size]
                val isSunny = icon == Icons.Default.WbSunny
                val temp = 60 + (i * 2) % 15
                val time = "${9 + i}:00 AM"

                checkpoints.add(WeatherCheckpoint(LatLng(lat, lng), temp, time, icon, isSunny))
                break
            }
            accumulated += d
        }
    }
    
    return checkpoints
}

suspend fun fetchRoute(start: LatLng, end: LatLng): List<LatLng>? = withContext(Dispatchers.IO) {
    try {
        val urlString = "http://router.project-osrm.org/route/v1/driving/${start.longitude},${start.latitude};${end.longitude},${end.latitude}?overview=full&geometries=geojson"
        val url = URL(urlString)
        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        
        if (connection.responseCode == HttpURLConnection.HTTP_OK) {
            val reader = BufferedReader(InputStreamReader(connection.inputStream))
            val response = StringBuilder()
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                response.append(line)
            }
            reader.close()
            
            val jsonObject = JSONObject(response.toString())
            val routes = jsonObject.optJSONArray("routes")
            if (routes != null && routes.length() > 0) {
                val routeObj = routes.getJSONObject(0)
                val geometry = routeObj.getJSONObject("geometry")
                val coordinates = geometry.getJSONArray("coordinates")
                
                val path = mutableListOf<LatLng>()
                for (i in 0 until coordinates.length()) {
                    val coord = coordinates.getJSONArray(i)
                    val lng = coord.getDouble(0)
                    val lat = coord.getDouble(1)
                    path.add(LatLng(lat, lng))
                }
                return@withContext path
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
    return@withContext null
}

suspend fun geocodeLocation(context: Context, locationName: String): LatLng? = withContext(Dispatchers.IO) {
    try {
        val geocoder = Geocoder(context)
        @Suppress("DEPRECATION")
        val addresses = geocoder.getFromLocationName(locationName, 1)
        if (!addresses.isNullOrEmpty()) {
            val address = addresses[0]
            return@withContext LatLng(address.latitude, address.longitude)
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
    return@withContext null
}

@Composable
fun NavigationMapScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var locationA by remember { mutableStateOf("New York") }
    var locationB by remember { mutableStateOf("Philadelphia") }

    var suggestionsA by remember { mutableStateOf(emptyList<String>()) }
    var suggestionsB by remember { mutableStateOf(emptyList<String>()) }

    LaunchedEffect(locationA) {
        if (locationA.length >= 3) {
            delay(500) // Debounce typing
            suggestionsA = fetchSuggestions(locationA)
        } else {
            suggestionsA = emptyList()
        }
    }

    LaunchedEffect(locationB) {
        if (locationB.length >= 3) {
            delay(500) // Debounce typing
            suggestionsB = fetchSuggestions(locationB)
        } else {
            suggestionsB = emptyList()
        }
    }

    var origin by remember { mutableStateOf(LatLng(40.7128, -74.0060)) }
    var destination by remember { mutableStateOf(LatLng(39.9526, -75.1652)) }
    
    var route by remember { mutableStateOf(listOf(
        origin,
        destination
    )) }
    
    var checkpoints by remember { mutableStateOf(calculateCheckpoints(route, 3)) }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(40.3, -74.5), 8f)
    }

    Box(modifier = modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            uiSettings = MapUiSettings(zoomControlsEnabled = false)
        ) {
            Polyline(
                points = route,
                color = PinkPrimary,
                width = 16f
            )

            // Origin Marker
            MarkerComposable(
                state = MarkerState(position = origin),
            ) {
                CustomMarker(text = "Origin", isOrigin = true)
            }

            // Destination Marker
            MarkerComposable(
                state = MarkerState(position = destination),
            ) {
                CustomMarker(text = "Destination", isOrigin = false)
            }
            
            // Weather Checkpoints
            checkpoints.forEach { checkpoint ->
                MarkerComposable(
                    state = MarkerState(position = checkpoint.location),
                    title = "${checkpoint.temp}°",
                ) {
                    WeatherBubble(checkpoint)
                }
            }
        }

        // Top Floating Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(WindowInsets.statusBars.asPaddingValues())
                .padding(16.dp)
                .align(Alignment.TopCenter)
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left icons with connecting line
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(32.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(GrayBackground, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(GrayIcon, CircleShape)
                            )
                        }
                        
                        Canvas(modifier = Modifier.height(32.dp).width(24.dp).padding(vertical = 4.dp)) {
                            drawLine(
                                color = GrayIcon,
                                start = Offset(size.width / 2, 0f),
                                end = Offset(size.width / 2, size.height),
                                strokeWidth = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                            )
                        }
                        
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(PinkPrimary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp).rotate(-45f)
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.width(12.dp))
                    
                    // Text Fields
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        LocationTextField(
                            value = locationA, 
                            onValueChange = { locationA = it },
                            suggestions = suggestionsA,
                            onSuggestionSelected = { locationA = it }
                        )
                        LocationTextField(
                            value = locationB, 
                            onValueChange = { locationB = it },
                            suggestions = suggestionsB,
                            onSuggestionSelected = { locationB = it }
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Button(
                    onClick = {
                        coroutineScope.launch {
                            val startCoord = geocodeLocation(context, locationA)
                            val endCoord = geocodeLocation(context, locationB)
                            
                            if (startCoord != null && endCoord != null) {
                                origin = startCoord
                                destination = endCoord
                                
                                val fetchedRoute = fetchRoute(startCoord, endCoord)
                                if (fetchedRoute != null && fetchedRoute.isNotEmpty()) {
                                    route = fetchedRoute
                                    checkpoints = calculateCheckpoints(fetchedRoute, 4)
                                } else {
                                    // Fallback to straight line
                                    route = listOf(startCoord, endCoord)
                                    checkpoints = calculateCheckpoints(route, 4)
                                }
                                
                                val bounds = LatLngBounds.Builder()
                                    .include(startCoord)
                                    .include(endCoord)
                                    .build()
                                    
                                cameraPositionState.animate(
                                    update = CameraUpdateFactory.newLatLngBounds(bounds, 150),
                                    durationMs = 1000
                                )
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PinkPrimary),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Get Direction",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationTextField(
    value: String, 
    onValueChange: (String) -> Unit,
    suggestions: List<String> = emptyList(),
    onSuggestionSelected: (String) -> Unit = {}
) {
    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(suggestions) {
        if (suggestions.isNotEmpty()) {
            expanded = true
        }
    }

    ExposedDropdownMenuBox(
        expanded = expanded && suggestions.isNotEmpty(),
        onExpandedChange = { expanded = !expanded }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(GrayBackground, RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp)
                .menuAnchor(),
            contentAlignment = Alignment.CenterStart
        ) {
            BasicTextField(
                value = value,
                onValueChange = {
                    onValueChange(it)
                    expanded = true
                },
                textStyle = TextStyle(
                    color = Color.Black,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                ),
                cursorBrush = SolidColor(PinkPrimary),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (suggestions.isNotEmpty()) {
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(Color.White)
            ) {
                suggestions.forEach { suggestion ->
                    DropdownMenuItem(
                        text = { 
                            Text(
                                text = suggestion, 
                                color = Color.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            ) 
                        },
                        onClick = {
                            onSuggestionSelected(suggestion)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CustomMarker(text: String, isOrigin: Boolean) {
    val color = if (isOrigin) Color(0xFFD1D5DB) else PinkPrimary
    val textColor = if (isOrigin) Color.Black else Color.White
    
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .background(color, RoundedCornerShape(4.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = text,
                color = textColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .size(16.dp)
                .background(color, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = if (isOrigin) Color.Black else Color.White,
                modifier = Modifier.size(10.dp).rotate(-45f)
            )
        }
    }
}

@Composable
fun WeatherBubble(checkpoint: WeatherCheckpoint) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 8.dp,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(if (checkpoint.isSunny) Color(0xFFFFF7E6) else Color(0xFFF3F4F6), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = checkpoint.icon,
                        contentDescription = "Weather",
                        tint = if (checkpoint.isSunny) Color(0xFFFDB813) else Color(0xFF6B7280),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "${checkpoint.temp}°",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1F2937),
                    fontSize = 16.sp
                )
                Text(
                    text = checkpoint.time,
                    color = Color(0xFF6B7280),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        // Small triangle pointing down
        Canvas(modifier = Modifier.size(width = 12.dp, height = 8.dp)) {
            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width / 2f, size.height)
                close()
            }
            drawPath(path = path, color = Color.White)
        }
    }
}
