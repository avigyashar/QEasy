package com.example.qeasy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Map View Theme Colors
private val MapBackground = Color(0xFFEAF2F8)
private val RoadColor = Color(0xFFFFFFFF)
private val RiverColor = Color(0xFFD0E6F8)
private val ParkColor = Color(0xFFE2F3E5)
private val PrimaryBlue = Color(0xFF3D85F1)
private val DarkBlue = Color(0xFF172B43)
private val TextGray = Color(0xFF607289)
private val BorderColor = Color(0xFFE2E9F1)
private val HealthcareColor = Color(0xFFE53935)
private val BankingColor = Color(0xFF1E88E5)
private val PublicColor = Color(0xFF43A047)

// Data model for map location points
data class MapLocation(
    val id: String,
    val name: String,
    val service: String,
    val category: String,
    val queueNumber: String,
    val waitTime: Int,
    val distance: String,
    val address: String,
    val normX: Float, // 0.0f to 1.0f on map canvas
    val normY: Float, // 0.0f to 1.0f on map canvas
)

// Sample Map Locations
val sampleMapLocations = listOf(
    MapLocation(
        id = "1",
        name = "CityCare Clinic",
        service = "General OPD",
        category = "Healthcare",
        queueNumber = "A-042",
        waitTime = 18,
        distance = "0.8 km",
        address = "123 Health Ave, Sector 4",
        normX = 0.45f,
        normY = 0.35f
    ),
    MapLocation(
        id = "2",
        name = "Everest Bank",
        service = "Account services",
        category = "Banking",
        queueNumber = "B-018",
        waitTime = 12,
        distance = "1.2 km",
        address = "45 Financial Blvd, Downtown",
        normX = 0.70f,
        normY = 0.48f
    ),
    MapLocation(
        id = "3",
        name = "Ward Service Center",
        service = "Citizen services",
        category = "Public",
        queueNumber = "C-067",
        waitTime = 29,
        distance = "2.5 km",
        address = "89 Civic Plaza, City Center",
        normX = 0.28f,
        normY = 0.62f
    ),
    MapLocation(
        id = "4",
        name = "Metro Health Hub",
        service = "Specialist OPD",
        category = "Healthcare",
        queueNumber = "A-099",
        waitTime = 5,
        distance = "3.1 km",
        address = "200 Metro Road, West End",
        normX = 0.82f,
        normY = 0.25f
    ),
    MapLocation(
        id = "5",
        name = "Global Capital Bank",
        service = "Teller & Cash",
        category = "Banking",
        queueNumber = "B-045",
        waitTime = 22,
        distance = "1.9 km",
        address = "12 Commerce St, Financial District",
        normX = 0.20f,
        normY = 0.28f
    )
)

@Composable
fun MapViewScreen(
    onBackClick: () -> Unit = {},
    onLocationSelect: (MapLocation) -> Unit = {}
) {
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedLocation by remember { mutableStateOf<MapLocation?>(sampleMapLocations.first()) }
    var searchQuery by remember { mutableStateOf("") }
    var zoomLevel by remember { mutableFloatStateOf(1.0f) }

    val categories = listOf("All", "Healthcare", "Banking", "Public")

    val filteredLocations = remember(selectedCategory, searchQuery) {
        sampleMapLocations.filter { loc ->
            val matchesCat = selectedCategory == "All" || loc.category == selectedCategory
            val matchesSearch = searchQuery.isEmpty() ||
                    loc.name.contains(searchQuery, ignoreCase = true) ||
                    loc.service.contains(searchQuery, ignoreCase = true)
            matchesCat && matchesSearch
        }
    }

    Scaffold(
        containerColor = MapBackground
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Interactive Map Canvas with Route Lines and Zoom
            StylizedMapCanvas(
                locations = filteredLocations,
                selectedLocation = selectedLocation,
                zoomLevel = zoomLevel,
                onMarkerClick = { loc ->
                    selectedLocation = loc
                    onLocationSelect(loc)
                }
            )

            // Top Header & Filters Overlay
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Search & Back Bar
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, BorderColor)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = DarkBlue
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = Color(0xFF8997A8)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(
                                fontSize = 14.sp,
                                color = DarkBlue
                            ),
                            decorationBox = { innerTextField ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search queues on map...",
                                            fontSize = 14.sp,
                                            color = TextGray
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Category Chips Filter with Location Counts
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val count = if (cat == "All") {
                            sampleMapLocations.size
                        } else {
                            sampleMapLocations.count { it.category == cat }
                        }
                        MapCategoryChip(
                            text = cat,
                            count = count,
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat }
                        )
                    }
                }
            }

            // Map Controls (Zoom In, Zoom Out, My Location, View List)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 220.dp, end = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Zoom In
                FloatingActionButton(
                    onClick = {
                        if (zoomLevel < 2.0f) zoomLevel += 0.25f
                    },
                    containerColor = Color.White,
                    contentColor = DarkBlue,
                    shape = CircleShape,
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Zoom In"
                    )
                }

                // Zoom Out
                FloatingActionButton(
                    onClick = {
                        if (zoomLevel > 0.75f) zoomLevel -= 0.25f
                    },
                    containerColor = Color.White,
                    contentColor = DarkBlue,
                    shape = CircleShape,
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Zoom Out"
                    )
                }

                // Re-center My Location
                FloatingActionButton(
                    onClick = {
                        selectedLocation = sampleMapLocations.first()
                        zoomLevel = 1.0f
                    },
                    containerColor = Color.White,
                    contentColor = PrimaryBlue,
                    shape = CircleShape,
                    modifier = Modifier.size(46.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "My Location"
                    )
                }

                // Toggle List View
                FloatingActionButton(
                    onClick = onBackClick,
                    containerColor = DarkBlue,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier.size(46.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.List,
                        contentDescription = "List View"
                    )
                }
            }

            // Bottom Location Details Carousel Card
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Text(
                    text = "${filteredLocations.size} queue locations nearby",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkBlue,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = filteredLocations, key = { it.id }) { loc ->
                        MapLocationCard(
                            location = loc,
                            isSelected = selectedLocation?.id == loc.id,
                            onClick = { selectedLocation = loc }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MapCategoryChip(
    text: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50.dp),
        color = if (selected) PrimaryBlue else Color.White,
        shadowElevation = 3.dp,
        border = if (selected) null else BorderStroke(1.dp, BorderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else TextGray
            )
            Spacer(modifier = Modifier.width(4.dp))
            Surface(
                shape = CircleShape,
                color = if (selected) Color.White.copy(alpha = 0.25f) else Color(0xFFF0F4F8)
            ) {
                Text(
                    text = count.toString(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (selected) Color.White else PrimaryBlue,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun StylizedMapCanvas(
    locations: List<MapLocation>,
    selectedLocation: MapLocation?,
    zoomLevel: Float,
    onMarkerClick: (MapLocation) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthPx = constraints.maxWidth.toFloat() * zoomLevel
        val heightPx = constraints.maxHeight.toFloat() * zoomLevel

        val userLocation = Offset(widthPx * 0.50f, heightPx * 0.50f)

        // Canvas background with rivers, roads, route lines, and parks
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Draw Parks
            drawRect(
                color = ParkColor,
                topLeft = Offset(widthPx * 0.05f, heightPx * 0.15f),
                size = Size(widthPx * 0.35f, heightPx * 0.20f)
            )
            drawRect(
                color = ParkColor,
                topLeft = Offset(widthPx * 0.60f, heightPx * 0.55f),
                size = Size(widthPx * 0.30f, heightPx * 0.25f)
            )

            // Draw River
            val riverPath = Path().apply {
                moveTo(0f, heightPx * 0.40f)
                cubicTo(
                    widthPx * 0.3f, heightPx * 0.35f,
                    widthPx * 0.6f, heightPx * 0.50f,
                    widthPx, heightPx * 0.45f
                )
            }
            drawPath(
                path = riverPath,
                color = RiverColor,
                style = Stroke(width = 40.dp.toPx())
            )

            // Main Avenues
            drawLine(
                color = RoadColor,
                start = Offset(0f, heightPx * 0.30f),
                end = Offset(widthPx, heightPx * 0.30f),
                strokeWidth = 20.dp.toPx()
            )
            drawLine(
                color = RoadColor,
                start = Offset(0f, heightPx * 0.65f),
                end = Offset(widthPx, heightPx * 0.65f),
                strokeWidth = 20.dp.toPx()
            )
            drawLine(
                color = RoadColor,
                start = Offset(widthPx * 0.35f, 0f),
                end = Offset(widthPx * 0.35f, heightPx),
                strokeWidth = 20.dp.toPx()
            )
            drawLine(
                color = RoadColor,
                start = Offset(widthPx * 0.72f, 0f),
                end = Offset(widthPx * 0.72f, heightPx),
                strokeWidth = 20.dp.toPx()
            )

            // Secondary Roads
            drawLine(
                color = RoadColor,
                start = Offset(0f, heightPx * 0.18f),
                end = Offset(widthPx, heightPx * 0.18f),
                strokeWidth = 10.dp.toPx()
            )
            drawLine(
                color = RoadColor,
                start = Offset(0f, heightPx * 0.82f),
                end = Offset(widthPx, heightPx * 0.82f),
                strokeWidth = 10.dp.toPx()
            )
            drawLine(
                color = RoadColor,
                start = Offset(widthPx * 0.15f, 0f),
                end = Offset(widthPx * 0.15f, heightPx),
                strokeWidth = 10.dp.toPx()
            )

            // Draw Dashed Route Path to Selected Location
            selectedLocation?.let { selected ->
                val targetOffset = Offset(selected.normX * widthPx, selected.normY * heightPx)
                drawLine(
                    color = PrimaryBlue,
                    start = userLocation,
                    end = targetOffset,
                    strokeWidth = 4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 15f), 0f)
                )
            }

            // User Current Location Pulse Dot
            drawCircle(
                color = PrimaryBlue.copy(alpha = 0.25f),
                radius = 24.dp.toPx(),
                center = userLocation
            )
            drawCircle(
                color = PrimaryBlue,
                radius = 8.dp.toPx(),
                center = userLocation
            )
            drawCircle(
                color = Color.White,
                radius = 3.dp.toPx(),
                center = userLocation
            )
        }

        // Location Markers overlay
        locations.forEach { loc ->
            val posX = (loc.normX * widthPx).dp
            val posY = (loc.normY * heightPx).dp

            val isSelected = selectedLocation?.id == loc.id
            val pinColor = when (loc.category) {
                "Healthcare" -> HealthcareColor
                "Banking" -> BankingColor
                else -> PublicColor
            }

            Box(
                modifier = Modifier
                    .offset(x = posX, y = posY)
                    .clickable { onMarkerClick(loc) }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isSelected) {
                        // Selected Pin Callout Popup
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = DarkBlue,
                            shadowElevation = 6.dp,
                            modifier = Modifier.padding(bottom = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = loc.name,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${loc.waitTime}m",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFFD54F)
                                )
                            }
                        }
                    }

                    // Location Pin Icon
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) pinColor else Color.White,
                        border = BorderStroke(2.dp, pinColor),
                        shadowElevation = if (isSelected) 8.dp else 4.dp,
                        modifier = Modifier.size(if (isSelected) 36.dp else 28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = loc.name,
                                tint = if (isSelected) Color.White else pinColor,
                                modifier = Modifier.size(if (isSelected) 22.dp else 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapLocationCard(
    location: MapLocation,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(280.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        border = BorderStroke(
            if (isSelected) 2.dp else 1.dp,
            if (isSelected) PrimaryBlue else BorderColor
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isSelected) 6.dp else 2.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Category Tag Badge
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = when (location.category) {
                        "Healthcare" -> HealthcareColor.copy(alpha = 0.12f)
                        "Banking" -> BankingColor.copy(alpha = 0.12f)
                        else -> PublicColor.copy(alpha = 0.12f)
                    }
                ) {
                    Text(
                        text = location.category,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (location.category) {
                            "Healthcare" -> HealthcareColor
                            "Banking" -> BankingColor
                            else -> PublicColor
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.NearMe,
                        contentDescription = "Distance",
                        tint = PrimaryBlue,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = location.distance,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryBlue
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = location.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = DarkBlue
            )

            Text(
                text = location.service,
                fontSize = 11.sp,
                color = TextGray
            )

            Spacer(modifier = Modifier.height(10.dp))

            HorizontalDivider(color = BorderColor, thickness = 1.dp)

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Now serving",
                        fontSize = 10.sp,
                        color = TextGray
                    )
                    Text(
                        text = location.queueNumber,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = DarkBlue
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Est. wait",
                        fontSize = 10.sp,
                        color = TextGray
                    )
                    Text(
                        text = "${location.waitTime} min",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF16468A)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = { /* Join remote queue action */ },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryBlue
                ),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    text = "Join Remote Queue",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Map View Screen")
@Composable
fun MapViewScreenPreview() {
    MaterialTheme {
        MapViewScreen()
    }
}
