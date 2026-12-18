package com.example.qeasy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Colors from UI design
private val BackgroundColor = Color(0xFFF8FAFD)
private val PrimaryBlue = Color(0xFF3D85F1)
private val DarkBlue = Color(0xFF172B43)
private val TextGray = Color(0xFF607289)
private val BorderColor = Color(0xFFE2E9F1)
private val LightBlue = Color(0xFFEBF3FF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                ExploreQueueScreen()
            }
        }
    }
}

// Queue data model
data class QueueItem(
    val name: String,
    val service: String,
    val queueNumber: String,
    val waitTime: Int,
    val category: String,
)

// Sample queue data
val queueList = listOf(
    QueueItem(
        name = "CityCare Clinic",
        service = "General OPD",
        queueNumber = "A-042",
        waitTime = 18,
        category = "Healthcare",
    ),
    QueueItem(
        name = "Everest Bank",
        service = "Account services",
        queueNumber = "B-018",
        waitTime = 12,
        category = "Banking",
    ),
    QueueItem(
        name = "Ward Service Center",
        service = "Citizen services",
        queueNumber = "C-067",
        waitTime = 29,
        category = "Public",
    ),
)

@Composable
fun ExploreQueueScreen() {

    var showMapView by remember { mutableStateOf(false) }
    var activeLiveTicket by remember { mutableStateOf<QueueItem?>(null) }
    var searchText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    if (activeLiveTicket != null) {
        val ticket = activeLiveTicket!!
        LiveQueueScreen(
            locationName = ticket.name,
            serviceName = ticket.service,
            ticketNumber = "A-049",
            nowServing = ticket.queueNumber,
            waitTimeMinutes = ticket.waitTime,
            positionAhead = 7,
            onBackClick = { activeLiveTicket = null }
        )
        return
    }

    if (showMapView) {
        MapViewScreen(
            onBackClick = { showMapView = false },
            onJoinQueue = { mapLoc ->
                showMapView = false
                activeLiveTicket = QueueItem(
                    name = mapLoc.name,
                    service = mapLoc.service,
                    queueNumber = mapLoc.queueNumber,
                    waitTime = mapLoc.waitTime,
                    category = mapLoc.category
                )
            }
        )
        return
    }

    val categories = listOf(
        "All",
        "Healthcare",
        "Banking",
        "Public",
    )

    // Search and category filtering
    val filteredQueues = queueList.filter { queue ->

        val matchesSearch =
            queue.name.contains(searchText, ignoreCase = true) ||
                    queue.service.contains(searchText, ignoreCase = true)

        val matchesCategory =
            (selectedCategory == "All") ||
                    (queue.category == selectedCategory)

        matchesSearch && matchesCategory
    }

    Scaffold(
        containerColor = BackgroundColor,
        bottomBar = {
            BottomNavigationBar()
        }
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(BackgroundColor)
                .padding(horizontal = 24.dp)
        ) {

            Spacer(modifier = Modifier.height(20.dp))

            // Screen title
            Text(
                text = "Explore queues",
                fontSize = 25.sp,
                fontWeight = FontWeight.ExtraBold,
                color = DarkBlue
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Find a service near your location",
                fontSize = 13.sp,
                color = TextGray
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Search bar
            SearchBar(
                searchText = searchText,
                onSearchChange = {
                    searchText = it
                }
            )

            Spacer(modifier = Modifier.height(15.dp))

            // Category filters
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                categories.forEach { category ->

                    CategoryChip(
                        text = category,
                        selected = selectedCategory == category,
                        onClick = {
                            selectedCategory = category
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Section heading
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Text(
                    text = "Available remote queues",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkBlue
                )

                TextButton(
                    onClick = {
                        showMapView = true
                    },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = "Map view",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryBlue
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Queue cards
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(13.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {

                items(items = filteredQueues, key = { it.name }) { queue ->

                    QueueCard(
                        queue = queue,
                        onClick = { activeLiveTicket = queue }
                    )
                }

                if (filteredQueues.isEmpty()) {
                    item(key = "empty_state") {
                        Text(
                            text = "No queues found",
                            color = TextGray,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 30.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SearchBar(
    searchText: String,
    onSearchChange: (String) -> Unit
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(
                color = Color.White,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = "Search",
            tint = Color(0xFF8997A8)
        )

        Spacer(modifier = Modifier.width(12.dp))

        BasicTextField(
            value = searchText,
            onValueChange = onSearchChange,
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(
                fontSize = 13.sp,
                color = DarkBlue
            ),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (searchText.isEmpty()) {
                        Text(
                            text = "Search clinic, bank or service",
                            fontSize = 13.sp,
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

@Composable
fun CategoryChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50.dp),
        color = if (selected) PrimaryBlue else Color.White,
        border = if (selected) null else BorderStroke(1.dp, BorderColor)
    ) {

        Text(
            text = text,
            modifier = Modifier.padding(
                horizontal = 12.dp,
                vertical = 7.dp
            ),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else TextGray
        )
    }
}

@Composable
fun QueueCard(
    queue: QueueItem,
    onClick: () -> Unit = {}
) {

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        border = BorderStroke(
            1.dp,
            BorderColor
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp
        )
    ) {

        Column(
            modifier = Modifier.padding(
                horizontal = 16.dp,
                vertical = 16.dp
            )
        ) {

            // Queue name and service
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .background(
                            LightBlue,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {

                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Column {
                    Text(
                        text = queue.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkBlue
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = queue.service,
                        fontSize = 12.sp,
                        color = TextGray
                    )
                }
            }

            Spacer(modifier = Modifier.height(15.dp))

            HorizontalDivider(
                color = BorderColor,
                thickness = 1.dp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Queue number and waiting time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Column {

                    Text(
                        text = "Now serving",
                        fontSize = 11.sp,
                        color = TextGray
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = queue.queueNumber,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = DarkBlue
                    )
                }

                Column {

                    Text(
                        text = "Est. wait",
                        fontSize = 11.sp,
                        color = TextGray
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "${queue.waitTime} min",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF16468A)
                    )
                }
            }
        }
    }
}

@Composable
fun BottomNavigationBar() {

    NavigationBar(
        containerColor = Color.White,
        tonalElevation = 0.dp
    ) {

        NavigationBarItem(
            selected = false,
            onClick = {},
            icon = {
                Icon(
                    Icons.Default.Home,
                    contentDescription = "Home"
                )
            },
            label = {
                Text("Home", fontSize = 11.sp)
            },
            colors = navigationColors()
        )

        NavigationBarItem(
            selected = true,
            onClick = {},
            icon = {
                Icon(
                    Icons.Default.Search,
                    contentDescription = "Explore"
                )
            },
            label = {
                Text("Explore", fontSize = 11.sp)
            },
            colors = navigationColors()
        )

        NavigationBarItem(
            selected = false,
            onClick = {},
            icon = {
                Icon(
                    Icons.AutoMirrored.Filled.FormatListBulleted,
                    contentDescription = "My queues"
                )
            },
            label = {
                Text("My queues", fontSize = 11.sp)
            },
            colors = navigationColors()
        )

        NavigationBarItem(
            selected = false,
            onClick = {},
            icon = {
                Icon(
                    Icons.Default.Person,
                    contentDescription = "Profile"
                )
            },
            label = {
                Text("Profile", fontSize = 11.sp)
            },
            colors = navigationColors()
        )
    }
}

@Composable
private fun navigationColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = PrimaryBlue,
    selectedTextColor = PrimaryBlue,
    unselectedIconColor = Color(0xFF8997A8),
    unselectedTextColor = Color(0xFF8997A8),
    indicatorColor = LightBlue
)

@Preview(showBackground = true, name = "Explore Queue Screen")
@Composable
fun ExploreQueueScreenPreview() {
    MaterialTheme {
        ExploreQueueScreen()
    }
}

@Preview(showBackground = true, name = "Queue Card Preview")
@Composable
fun QueueCardPreview() {
    MaterialTheme {
        QueueCard(
            queue = QueueItem(
                name = "CityCare Clinic",
                service = "General OPD",
                queueNumber = "A-042",
                waitTime = 18,
                category = "Healthcare"
            )
        )
    }
}

@Preview(showBackground = true, name = "Search Bar Preview")
@Composable
fun SearchBarPreview() {
    MaterialTheme {
        SearchBar(
            searchText = "",
            onSearchChange = {}
        )
    }
}

@Preview(showBackground = true, name = "Category Chip Preview")
@Composable
fun CategoryChipPreview() {
    MaterialTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CategoryChip(text = "All", selected = true, onClick = {})
            CategoryChip(text = "Healthcare", selected = false, onClick = {})
        }
    }
}

@Preview(showBackground = true, name = "Bottom Navigation Bar Preview")
@Composable
fun BottomNavigationBarPreview() {
    MaterialTheme {
        BottomNavigationBar()
    }
}
