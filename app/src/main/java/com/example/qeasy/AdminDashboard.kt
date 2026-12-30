
package com.example.qeasy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore

data class AdminService(
    val id: String,
    val name: String,
    val address: String,
    val isOpen: Boolean
)

data class AdminUser(
    val id: String,
    val email: String
)

data class AdminToken(
    val id: String,
    val serviceId: String,
    val serviceName: String,
    val date: String,
    val number: Long,
    val uid: String,
    val status: String,
    val channel: String
)

private val Navy = Color(0xFF173B67)
private val Blue = Color(0xFF3478D4)
private val ScreenBackground = Color(0xFFF3F6FB)
private val Green = Color(0xFF21865A)
private val Red = Color(0xFFD64545)
private val Orange = Color(0xFFE39A32)

@Composable
fun AnalyticsStatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 142.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Medium
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.12f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.padding(9.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = value,
                fontSize = 29.sp,
                fontWeight = FontWeight.Bold,
                color = Navy
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
    }
}

@Composable
fun AnalyticsScreen(
    tokens: List<AdminToken>,
    totalUsers: Int,
    pendingReports: Int,
    tokensLoading: Boolean,
    tokensError: String,
    onRefresh: () -> Unit
) {
    val latestDate = tokens.maxOfOrNull { it.date }

    val dailyTokens = if (latestDate != null) {
        tokens.count { it.date == latestDate }
    } else {
        0
    }

    val servedTokens = tokens.count {
        it.status.equals("SERVED", ignoreCase = true)
    }

    val waitingTokens = tokens.count {
        it.status.equals("WAITING", ignoreCase = true)
    }

    val cancelledTokens = tokens.count {
        it.status.equals("CANCELLED", ignoreCase = true)
    }

    val totalLoadedTokens = tokens.size.coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Analytics Overview",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )

                Text(
                    text = "Organisation performance at a glance",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            IconButton(
                onClick = onRefresh,
                enabled = !tokensLoading
            ) {
                Icon(
                    imageVector = Icons.Default.Analytics,
                    contentDescription = "Refresh analytics",
                    tint = Blue
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                bottom = 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Navy
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "Organisation Overview",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 13.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "QEasy Dashboard",
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Monitor your queue and service activity.",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 12.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = if (latestDate != null) {
                                "Latest queue date: $latestDate"
                            } else {
                                "No queue activity available"
                            },
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Key Statistics",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        AnalyticsStatCard(
                            title = "Daily Queue Tokens",
                            value = when {
                                tokensLoading -> "..."
                                tokensError.isNotEmpty() -> "--"
                                else -> dailyTokens.toString()
                            },
                            subtitle = "Tokens on latest date",
                            icon = Icons.Default.ConfirmationNumber,
                            accent = Blue
                        )
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        AnalyticsStatCard(
                            title = "Total Users",
                            value = totalUsers.toString(),
                            subtitle = "Registered users",
                            icon = Icons.Default.People,
                            accent = Green
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        AnalyticsStatCard(
                            title = "Served Tokens",
                            value = when {
                                tokensLoading -> "..."
                                tokensError.isNotEmpty() -> "--"
                                else -> servedTokens.toString()
                            },
                            subtitle = "Successfully served",
                            icon = Icons.Default.Analytics,
                            accent = Green
                        )
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        AnalyticsStatCard(
                            title = "Pending Reports",
                            value = pendingReports.toString(),
                            subtitle = "Reports awaiting resolution",
                            icon = Icons.Default.Business,
                            accent = Orange
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Queue Status Breakdown",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    ),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        if (tokensLoading) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = Blue
                            )
                        } else if (tokensError.isNotEmpty()) {
                            Text(
                                text = "Queue information could not be loaded.",
                                color = Red,
                                fontSize = 13.sp
                            )
                        } else if (tokens.isEmpty()) {
                            Text(
                                text = "No queue records available yet.",
                                color = Color.Gray,
                                fontSize = 13.sp
                            )
                        } else {
                            QueueStatusRow(
                                label = "Waiting",
                                count = waitingTokens,
                                total = totalLoadedTokens,
                                color = Orange
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            QueueStatusRow(
                                label = "Served",
                                count = servedTokens,
                                total = totalLoadedTokens,
                                color = Green
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            QueueStatusRow(
                                label = "Cancelled",
                                count = cancelledTokens,
                                total = totalLoadedTokens,
                                color = Red
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Analytics information is based on the queue records currently loaded from Firebase.",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
fun QueueStatusRow(
    label: String,
    count: Int,
    total: Int,
    color: Color
) {
    val progress = count.toFloat() / total.toFloat()

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                color = Navy,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = count.toString(),
                color = color,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(7.dp))

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = color,
            trackColor = color.copy(alpha = 0.12f)
        )
    }
}

@Composable
fun AdminDashboard(onSignOut: () -> Unit = {}) {

    val db = remember {
        FirebaseFirestore.getInstance()
    }

    var selectedTab by remember {
        mutableIntStateOf(0)
    }

    var pendingReports by remember {
        mutableIntStateOf(0)
    }

    var showReportScreen by remember {
        mutableStateOf(false)
    }

    DisposableEffect(Unit) {
        val listener = db.collection("reports")
            .whereEqualTo("status", "PENDING")
            .addSnapshotListener { snapshot, error ->
                if (error == null) {
                    pendingReports = snapshot?.size() ?: 0
                }
            }

        onDispose {
            listener.remove()
        }
    }

    if (showReportScreen) {
        AdminReportsScreen(
            onBack = {
                showReportScreen = false
            }
        )
        return
    }

    var services by remember {
        mutableStateOf<List<AdminService>>(emptyList())
    }

    var users by remember {
        mutableStateOf<List<AdminUser>>(emptyList())
    }

    var tokens by remember {
        mutableStateOf<List<AdminToken>>(emptyList())
    }

    var servicesLoading by remember {
        mutableStateOf(true)
    }

    var usersLoading by remember {
        mutableStateOf(true)
    }

    var tokensLoading by remember {
        mutableStateOf(false)
    }

    var servicesError by remember {
        mutableStateOf("")
    }

    var usersError by remember {
        mutableStateOf("")
    }

    var tokensError by remember {
        mutableStateOf("")
    }

    var cancellingTokenKey by remember {
        mutableStateOf<String?>(null)
    }

    var showAddDialog by remember {
        mutableStateOf(false)
    }

    var editingService by remember {
        mutableStateOf<AdminService?>(null)
    }

    var deletingService by remember {
        mutableStateOf<AdminService?>(null)
    }

    var serviceName by remember {
        mutableStateOf("")
    }

    var serviceAddress by remember {
        mutableStateOf("")
    }

    var formError by remember {
        mutableStateOf("")
    }

    var operationError by remember {
        mutableStateOf("")
    }

    var isSaving by remember {
        mutableStateOf(false)
    }

    fun fetchTokensForDays(
        days: List<Triple<String, String, String>>
    ) {
        if (days.isEmpty()) {
            tokens = emptyList()
            tokensLoading = false
            return
        }

        val loadedTokens = mutableListOf<AdminToken>()
        var remainingRequests = days.size
        var requestFailed = false

        days.forEach { dayInfo ->

            val serviceId = dayInfo.first
            val serviceName = dayInfo.second
            val date = dayInfo.third

            db.collection("services")
                .document(serviceId)
                .collection("days")
                .document(date)
                .collection("tokens")
                .get()
                .addOnSuccessListener { snapshot ->

                    snapshot.documents.forEach { document ->

                        val tokenNumber =
                            (document.get("number") as? Number)?.toLong() ?: 0L

                        loadedTokens.add(
                            AdminToken(
                                id = document.id,
                                serviceId = serviceId,
                                serviceName = serviceName,
                                date = date,
                                number = tokenNumber,
                                uid = document.getString("uid") ?: "Walk-in",
                                status = document.getString("status") ?: "UNKNOWN",
                                channel = document.getString("channel") ?: "Unknown"
                            )
                        )
                    }

                    remainingRequests--

                    if (remainingRequests == 0 && !requestFailed) {
                        tokens = loadedTokens.sortedWith(
                            compareBy<AdminToken> { it.date }
                                .thenBy { it.serviceName }
                                .thenBy { it.number }
                        )

                        tokensLoading = false
                        tokensError = ""
                    }
                }
                .addOnFailureListener { error ->

                    requestFailed = true
                    tokensLoading = false
                    tokensError = error.localizedMessage
                        ?: "Unable to load tokens."
                }
        }
    }

    fun loadTokens() {

        tokensLoading = true
        tokensError = ""

        db.collection("services")
            .get()
            .addOnSuccessListener { serviceSnapshot ->

                val serviceDocuments = serviceSnapshot.documents

                if (serviceDocuments.isEmpty()) {
                    tokens = emptyList()
                    tokensLoading = false
                    return@addOnSuccessListener
                }

                val availableDays =
                    mutableListOf<Triple<String, String, String>>()

                var remainingServiceRequests = serviceDocuments.size
                var dayRequestFailed = false

                serviceDocuments.forEach { serviceDocument ->

                    val currentServiceId = serviceDocument.id
                    val currentServiceName =
                        serviceDocument.getString("name") ?: serviceDocument.id

                    serviceDocument.reference
                        .collection("days")
                        .get()
                        .addOnSuccessListener { daySnapshot ->

                            daySnapshot.documents.forEach { dayDocument ->
                                availableDays.add(
                                    Triple(
                                        currentServiceId,
                                        currentServiceName,
                                        dayDocument.id
                                    )
                                )
                            }

                            remainingServiceRequests--

                            if (
                                remainingServiceRequests == 0 &&
                                !dayRequestFailed
                            ) {
                                fetchTokensForDays(availableDays)
                            }
                        }
                        .addOnFailureListener { error ->

                            dayRequestFailed = true
                            tokensLoading = false
                            tokensError = error.localizedMessage
                                ?: "Unable to load service dates."
                        }
                }
            }
            .addOnFailureListener { error ->
                tokensLoading = false
                tokensError = error.localizedMessage
                    ?: "Unable to load services."
            }
    }

    fun cancelToken(token: AdminToken) {

        val tokenKey =
            "${token.serviceId}/${token.date}/${token.id}"

        cancellingTokenKey = tokenKey
        tokensError = ""

        db.collection("services")
            .document(token.serviceId)
            .collection("days")
            .document(token.date)
            .collection("tokens")
            .document(token.id)
            .update("status", "CANCELLED")
            .addOnSuccessListener {

                tokens = tokens.map { existingToken ->

                    if (
                        existingToken.id == token.id &&
                        existingToken.serviceId == token.serviceId &&
                        existingToken.date == token.date
                    ) {
                        existingToken.copy(status = "CANCELLED")
                    } else {
                        existingToken
                    }
                }

                cancellingTokenKey = null
            }
            .addOnFailureListener { error ->
                cancellingTokenKey = null
                tokensError = error.localizedMessage
                    ?: "Unable to cancel token."
            }
    }

    LaunchedEffect(Unit) {
        loadTokens()
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab == 2 || selectedTab == 3) {
            loadTokens()
        }
    }

    DisposableEffect(db) {

        val servicesListener =
            db.collection("services")
                .addSnapshotListener { snapshot, error ->

                    if (error != null) {
                        servicesError = error.localizedMessage
                            ?: "Unable to load services."
                        servicesLoading = false
                    } else {
                        services = snapshot?.documents?.map { document ->
                            AdminService(
                                id = document.id,
                                name = document.getString("name") ?: document.id,
                                address = document.getString("address")
                                    ?: "Address not available",
                                isOpen = document.getBoolean("open") ?: false
                            )
                        } ?: emptyList()

                        servicesError = ""
                        servicesLoading = false
                    }
                }

        val usersListener =
            db.collection("users")
                .addSnapshotListener { snapshot, error ->

                    if (error != null) {
                        usersError = error.localizedMessage
                            ?: "Unable to load users."
                        usersLoading = false
                    } else {
                        users = snapshot?.documents?.map { document ->
                            AdminUser(
                                id = document.id,
                                email = document.getString("email")
                                    ?: "Email not available"
                            )
                        } ?: emptyList()

                        usersError = ""
                        usersLoading = false
                    }
                }

        onDispose {
            servicesListener.remove()
            usersListener.remove()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Navy)
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "QEasy",
                            color = Color.White,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "ADMIN CONTROL PANEL",
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { showReportScreen = true },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = Color.White
                            )
                        ) {
                            Text("View Reports")
                        }

                        TextButton(
                            onClick = onSignOut,
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = Color.White
                            )
                        ) {
                            Text("Sign Out")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = when (selectedTab) {
                        0 -> "Services"
                        1 -> "Users"
                        2 -> "Tokens"
                        else -> "Analytics"
                    },
                    color = Color.White,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Manage your organisation efficiently",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 12.sp
                )
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.White,
                contentColor = Navy
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Services", fontSize = 12.sp) },
                    icon = {
                        Icon(
                            Icons.Default.Business,
                            contentDescription = "Services"
                        )
                    }
                )

                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Users", fontSize = 12.sp) },
                    icon = {
                        Icon(
                            Icons.Default.People,
                            contentDescription = "Users"
                        )
                    }
                )

                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Tokens", fontSize = 12.sp) },
                    icon = {
                        Icon(
                            Icons.Default.ConfirmationNumber,
                            contentDescription = "Tokens"
                        )
                    }
                )

                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text("Analytics", fontSize = 12.sp) },
                    icon = {
                        Icon(
                            Icons.Default.Analytics,
                            contentDescription = "Analytics"
                        )
                    }
                )
            }

            when (selectedTab) {

                0 -> {

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Manage Services",
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Navy
                                )

                                Text(
                                    text = "Manage organisation services",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }

                            Button(
                                onClick = {
                                    serviceName = ""
                                    serviceAddress = ""
                                    formError = ""
                                    showAddDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Blue
                                )
                            ) {
                                Text(" + Add")
                            }
                        }

                        if (operationError.isNotEmpty()) {
                            Text(
                                text = operationError,
                                color = Red,
                                fontSize = 12.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        when {
                            servicesLoading -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = Blue)
                                }
                            }

                            servicesError.isNotEmpty() -> {
                                Text(
                                    text = servicesError,
                                    color = Red
                                )
                            }

                            services.isEmpty() -> {
                                Text("No services found.")
                            }

                            else -> {
                                Text(
                                    text = "${services.size} services found",
                                    color = Color.Gray,
                                    fontSize = 12.sp
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(
                                        items = services,
                                        key = { it.id }
                                    ) { service ->

                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = Color.White
                                            ),
                                            elevation = CardDefaults.cardElevation(2.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = service.name,
                                                        fontSize = 17.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Navy
                                                    )

                                                    Surface(
                                                        shape = RoundedCornerShape(20.dp),
                                                        color = if (service.isOpen)
                                                            Green.copy(alpha = 0.12f)
                                                        else
                                                            Red.copy(alpha = 0.12f)
                                                    ) {
                                                        Text(
                                                            text = if (service.isOpen) "OPEN" else "CLOSED",
                                                            modifier = Modifier.padding(
                                                                horizontal = 10.dp,
                                                                vertical = 5.dp
                                                            ),
                                                            color = if (service.isOpen) Green else Red,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(7.dp))

                                                Text(
                                                    text = service.address,
                                                    color = Color.Gray,
                                                    fontSize = 13.sp
                                                )

                                                Spacer(modifier = Modifier.height(8.dp))

                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    TextButton(
                                                        onClick = {
                                                            operationError = ""

                                                            db.collection("services")
                                                                .document(service.id)
                                                                .update("open", !service.isOpen)
                                                                .addOnFailureListener { error ->
                                                                    operationError =
                                                                        error.localizedMessage
                                                                            ?: "Status update failed."
                                                                }
                                                        }
                                                    ) {
                                                        Text(
                                                            if (service.isOpen) "Close" else "Open"
                                                        )
                                                    }

                                                    TextButton(
                                                        onClick = {
                                                            serviceName = service.name
                                                            serviceAddress = service.address
                                                            formError = ""
                                                            editingService = service
                                                        }
                                                    ) {
                                                        Text("Edit")
                                                    }

                                                    TextButton(
                                                        onClick = {
                                                            operationError = ""
                                                            deletingService = service
                                                        },
                                                        colors = ButtonDefaults.textButtonColors(
                                                            contentColor = Red
                                                        )
                                                    ) {
                                                        Text("Delete")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Registered Users",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = Navy
                        )

                        Text(
                            text = "${users.size} users found",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        when {
                            usersLoading -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = Blue)
                                }
                            }

                            usersError.isNotEmpty() -> {
                                Text(
                                    text = usersError,
                                    color = Red
                                )
                            }

                            users.isEmpty() -> {
                                Text("No users found.")
                            }

                            else -> {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(
                                        items = users,
                                        key = { it.id }
                                    ) { user ->

                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(15.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = Color.White
                                            ),
                                            elevation = CardDefaults.cardElevation(2.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = Blue.copy(alpha = 0.12f)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.People,
                                                        contentDescription = "User",
                                                        tint = Blue,
                                                        modifier = Modifier.padding(12.dp)
                                                    )
                                                }

                                                Spacer(modifier = Modifier.width(14.dp))

                                                Column {
                                                    Text(
                                                        text = "Registered User",
                                                        color = Navy,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 15.sp
                                                    )

                                                    Spacer(modifier = Modifier.height(4.dp))

                                                    Text(
                                                        text = user.email,
                                                        color = Color.Gray,
                                                        fontSize = 12.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Token Management",
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Navy
                                )

                                Text(
                                    text = "Manage customer queue tokens",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }

                            TextButton(
                                onClick = { loadTokens() },
                                enabled = !tokensLoading
                            ) {
                                Text("Refresh")
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (tokensError.isNotEmpty()) {
                            Text(
                                text = tokensError,
                                color = Red,
                                fontSize = 12.sp
                            )
                        }

                        when {
                            tokensLoading -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = Blue)
                                }
                            }

                            tokens.isEmpty() -> {
                                Text(
                                    text = "No tokens found.",
                                    color = Color.Gray
                                )
                            }

                            else -> {
                                Text(
                                    text = "${tokens.size} tokens found",
                                    color = Color.Gray,
                                    fontSize = 12.sp
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(
                                        items = tokens,
                                        key = {
                                            "${it.serviceId}_${it.date}_${it.id}"
                                        }
                                    ) { token ->

                                        val tokenKey =
                                            "${token.serviceId}/${token.date}/${token.id}"

                                        val isCancelling =
                                            cancellingTokenKey == tokenKey

                                        val isWaiting =
                                            token.status.equals(
                                                "WAITING",
                                                ignoreCase = true
                                            )

                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = Color.White
                                            ),
                                            elevation = CardDefaults.cardElevation(2.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "Token #${token.number}",
                                                        fontSize = 18.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Navy
                                                    )

                                                    Text(
                                                        text = token.status,
                                                        color = when {
                                                            isWaiting -> Green
                                                            token.status.equals("CANCELLED", true) -> Red
                                                            else -> Blue
                                                        },
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }

                                                Spacer(modifier = Modifier.height(10.dp))

                                                Text(
                                                    text = "Service: ${token.serviceName}",
                                                    color = Navy,
                                                    fontSize = 13.sp
                                                )

                                                Text(
                                                    text = "Date: ${token.date}",
                                                    color = Color.Gray,
                                                    fontSize = 12.sp
                                                )

                                                Text(
                                                    text = "Customer UID: ${token.uid}",
                                                    color = Color.Gray,
                                                    fontSize = 11.sp
                                                )

                                                Text(
                                                    text = "Channel: ${token.channel}",
                                                    color = Color.Gray,
                                                    fontSize = 12.sp
                                                )

                                                if (isWaiting) {
                                                    Spacer(modifier = Modifier.height(10.dp))

                                                    Button(
                                                        onClick = {
                                                            cancelToken(token)
                                                        },
                                                        enabled = !isCancelling,
                                                        modifier = Modifier.fillMaxWidth(),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = Red
                                                        )
                                                    ) {
                                                        Text(
                                                            if (isCancelling)
                                                                "Cancelling..."
                                                            else
                                                                "Cancel Token"
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    AnalyticsScreen(
                        tokens = tokens,
                        totalUsers = users.size,
                        pendingReports = pendingReports,
                        tokensLoading = tokensLoading,
                        tokensError = tokensError,
                        onRefresh = {
                            loadTokens()
                        }
                    )
                }
            }
        }

        if (showAddDialog) {
            AlertDialog(
                onDismissRequest = {
                    if (!isSaving) showAddDialog = false
                },
                title = {
                    Text("Add New Service")
                },
                text = {
                    Column {
                        OutlinedTextField(
                            value = serviceName,
                            onValueChange = {
                                serviceName = it
                                formError = ""
                            },
                            label = { Text("Service Name") },
                            singleLine = true,
                            enabled = !isSaving,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = serviceAddress,
                            onValueChange = {
                                serviceAddress = it
                                formError = ""
                            },
                            label = { Text("Address") },
                            singleLine = true,
                            enabled = !isSaving,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (formError.isNotEmpty()) {
                            Text(
                                text = formError,
                                color = Red
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = !isSaving,
                        onClick = {
                            if (
                                serviceName.isBlank() ||
                                serviceAddress.isBlank()
                            ) {
                                formError = "Please fill in both fields."
                            } else {
                                isSaving = true

                                db.collection("services")
                                    .add(
                                        mapOf(
                                            "name" to serviceName.trim(),
                                            "address" to serviceAddress.trim(),
                                            "open" to true
                                        )
                                    )
                                    .addOnSuccessListener {
                                        isSaving = false
                                        serviceName = ""
                                        serviceAddress = ""
                                        formError = ""
                                        showAddDialog = false
                                    }
                                    .addOnFailureListener { error ->
                                        isSaving = false
                                        formError = error.localizedMessage
                                            ?: "Unable to add service."
                                    }
                            }
                        }
                    ) {
                        Text("Save")
                    }
                },
                dismissButton = {
                    TextButton(
                        enabled = !isSaving,
                        onClick = {
                            showAddDialog = false
                            formError = ""
                        }
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }

        val currentEditingService = editingService

        if (currentEditingService != null) {
            AlertDialog(
                onDismissRequest = {
                    if (!isSaving) editingService = null
                },
                title = {
                    Text("Edit Service")
                },
                text = {
                    Column {
                        OutlinedTextField(
                            value = serviceName,
                            onValueChange = {
                                serviceName = it
                                formError = ""
                            },
                            label = { Text("Service Name") },
                            singleLine = true,
                            enabled = !isSaving,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = serviceAddress,
                            onValueChange = {
                                serviceAddress = it
                                formError = ""
                            },
                            label = { Text("Address") },
                            singleLine = true,
                            enabled = !isSaving,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (formError.isNotEmpty()) {
                            Text(
                                text = formError,
                                color = Red
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = !isSaving,
                        onClick = {
                            if (
                                serviceName.isBlank() ||
                                serviceAddress.isBlank()
                            ) {
                                formError = "Please fill in both fields."
                            } else {
                                isSaving = true

                                db.collection("services")
                                    .document(currentEditingService.id)
                                    .update(
                                        mapOf(
                                            "name" to serviceName.trim(),
                                            "address" to serviceAddress.trim()
                                        )
                                    )
                                    .addOnSuccessListener {
                                        isSaving = false
                                        editingService = null
                                        serviceName = ""
                                        serviceAddress = ""
                                        formError = ""
                                    }
                                    .addOnFailureListener { error ->
                                        isSaving = false
                                        formError = error.localizedMessage
                                            ?: "Unable to update service."
                                    }
                            }
                        }
                    ) {
                        Text("Update")
                    }
                },
                dismissButton = {
                    TextButton(
                        enabled = !isSaving,
                        onClick = {
                            editingService = null
                            formError = ""
                        }
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }

        val currentDeletingService = deletingService

        if (currentDeletingService != null) {
            AlertDialog(
                onDismissRequest = {
                    if (!isSaving) deletingService = null
                },
                title = {
                    Text("Delete Service?")
                },
                text = {
                    Text(
                        "Are you sure you want to delete " +
                                currentDeletingService.name + "?"
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = !isSaving,
                        onClick = {
                            isSaving = true

                            db.collection("services")
                                .document(currentDeletingService.id)
                                .delete()
                                .addOnSuccessListener {
                                    isSaving = false
                                    deletingService = null
                                    operationError = ""
                                }
                                .addOnFailureListener { error ->
                                    isSaving = false
                                    operationError = error.localizedMessage
                                        ?: "Unable to delete service."
                                    deletingService = null
                                }
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = Red
                        )
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(
                        enabled = !isSaving,
                        onClick = {
                            deletingService = null
                        }
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}
