package com.example.composeapp.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import com.example.composeapp.NavigationMap
import com.example.composeapp.data.DefaultDataRepository
import com.example.composeapp.data.Location
import com.example.composeapp.data.WeatherLocation
import com.example.composeapp.theme.MyApplicationTheme

@Composable
fun MainScreen(
  onItemClick: (NavKey) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: MainScreenViewModel = viewModel { MainScreenViewModel(DefaultDataRepository()) },
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  when (state) {
    MainScreenUiState.Loading -> {
      Column(modifier = modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator()
        Text("Loading weather data...")
      }
    }
    is MainScreenUiState.Success -> {
      MainScreenContent(data = (state as MainScreenUiState.Success).data, onItemClick = onItemClick, modifier = modifier)
    }
    is MainScreenUiState.Error -> {
      Text("Error loading data: ${(state as MainScreenUiState.Error).throwable.message}", modifier = modifier.padding(16.dp))
    }
  }
}

@Composable
internal fun MainScreenContent(data: List<WeatherLocation>, onItemClick: (NavKey) -> Unit, modifier: Modifier = Modifier) {
  Column(modifier = modifier.padding(16.dp)) { 
    Button(onClick = { onItemClick(NavigationMap) }, modifier = Modifier.fillMaxWidth()) {
      Text("Open Navigation Map")
    }
    Spacer(modifier = Modifier.height(16.dp))
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      items(data) { weatherLocation ->
        WeatherCard(weatherLocation)
      }
    }
  }
}

@Composable
fun WeatherCard(weatherLocation: WeatherLocation, modifier: Modifier = Modifier) {
  Card(modifier = modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(text = weatherLocation.location.name, style = MaterialTheme.typography.titleLarge)
      Spacer(modifier = Modifier.height(8.dp))
      if (weatherLocation.weather != null) {
        val weather = weatherLocation.weather
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
          Text(text = "${weather.temperature.value}°${weather.temperature.unit}")
          Text(text = weather.phrase)
        }
        Text(text = "Humidity: ${weather.humidity}% | Wind: ${weather.wind.speed} ${weather.wind.unit} ${weather.wind.direction}", style = MaterialTheme.typography.bodyMedium)
      } else {
        CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
      }
    }
  }
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
  MyApplicationTheme { 
    MainScreenContent(
      listOf(
        WeatherLocation(Location("New York", 40.713, -74.006), null)
      ), 
      onItemClick = {}
    ) 
  }
}

@Preview(showBackground = true, widthDp = 340)
@Composable
fun MainScreenPortraitPreview() {
  MyApplicationTheme { 
    MainScreenContent(
      listOf(
        WeatherLocation(Location("New York", 40.713, -74.006), null)
      ), 
      onItemClick = {}
    ) 
  }
}
