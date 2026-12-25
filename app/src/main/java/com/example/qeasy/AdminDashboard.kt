

package com.example.qeasy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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

@Composable
fun AdminDashboard(onSignOut: () -> Unit = {}) {

    val db = remember {
        FirebaseFirestore.getInstance()
    }

    val navy = Color(0xFF19365F)
    val blue = Color(0xFF3478D4)
    val backgroundColor = Color(0xFFF3F6FB)

    var selectedTab by remember {
        mutableIntStateOf(0)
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

    // Add Service states
    var showAddDialog by remember {
        mutableStateOf(false)
    }

    // Edit Service state
    var editingService by remember {
        mutableStateOf<AdminService?>(null)
    }

    // Delete Service state
    var deletingService by remember {
        mutableStateOf<AdminService?>(null)
    }

    // Service form fields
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

    // Load token documents from all services and dates.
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
                            (document.get("number") as? Number)
                                ?.toLong() ?: 0L

                        loadedTokens.add(
                            AdminToken(
                                id = document.id,
                                serviceId = serviceId,
                                serviceName = serviceName,
                                date = date,
                                number = tokenNumber,
                                uid = document.getString("uid")
                                    ?: "Walk-in",
                                status = document.getString("status")
                                    ?: "UNKNOWN",
                                channel = document.getString("channel")
                                    ?: "Unknown"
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
                        ?: "Unable to load tokens. Check your permissions."
                }
        }
    }

    // Load services, days and their tokens.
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
                        serviceDocument.getString("name")
                            ?: serviceDocument.id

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

    // Cancel a waiting token without deleting its document.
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
                    ?: "Unable to cancel token. Check permissions."
            }
    }

    // Reload tokens whenever the Tokens tab is opened.
    LaunchedEffect(selectedTab) {

        if (selectedTab == 2) {
            loadTokens()
        }
    }

    // Firebase real-time listeners for services and users.
    DisposableEffect(db) {

        val servicesListener =
            db.collection("services")
                .addSnapshotListener { snapshot, error ->

                    if (error != null) {

                        servicesError =
                            error.localizedMessage
                                ?: "Unable to load services"

                        servicesLoading = false

                    } else {

                        services = snapshot?.documents?.map { document ->

                            AdminService(
                                id = document.id,
                                name = document.getString("name")
                                    ?: document.id,
                                address = document.getString("address")
                                    ?: "Address not available",
                                isOpen = document.getBoolean("open")
                                    ?: false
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

                        usersError =
                            error.localizedMessage
                                ?: "Unable to load users"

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

    // Main Dashboard
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {

        Column(
            modifier = Modifier.fillMaxSize()
        ) {

            // Header with Admin Sign Out
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(navy)
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "QEasy",
                        color = Color.White,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold
                    )

                    TextButton(
                        onClick = onSignOut,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = "Sign Out",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Admin Dashboard",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Manage services, users and tokens",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 14.sp
                )
            }

            // Navigation tabs
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.White,
                contentColor = navy
            ) {

                Tab(
                    selected = selectedTab == 0,
                    onClick = {
                        selectedTab = 0
                    },
                    text = {
                        Text("Services")
                    }
                )

                Tab(
                    selected = selectedTab == 1,
                    onClick = {
                        selectedTab = 1
                    },
                    text = {
                        Text("Users")
                    }
                )

                Tab(
                    selected = selectedTab == 2,
                    onClick = {
                        selectedTab = 2
                    },
                    text = {
                        Text("Tokens")
                    }
                )
            }

            // SERVICES TAB
            if (selectedTab == 0) {

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {

                    Text(
                        text = "Manage Services",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = navy
                    )

                    Text(
                        text = "Live data from Firebase",
                        fontSize = 13.sp,
                        color = Color.Gray
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            serviceName = ""
                            serviceAddress = ""
                            formError = ""
                            showAddDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = blue
                        )
                    ) {
                        Text("Add Service")
                    }

                    if (operationError.isNotEmpty()) {

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = operationError,
                            color = Color.Red,
                            fontSize = 13.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    when {

                        servicesLoading -> {

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = blue)
                            }
                        }

                        servicesError.isNotEmpty() -> {

                            Text(
                                text = servicesError,
                                color = Color.Red
                            )
                        }

                        services.isEmpty() -> {

                            Text("No services found.")
                        }

                        else -> {

                            Text(
                                text = "${services.size} services found",
                                color = navy,
                                fontWeight = FontWeight.SemiBold
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement =
                                    Arrangement.spacedBy(12.dp)
                            ) {

                                items(
                                    items = services,
                                    key = { it.id }
                                ) { service ->

                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = Color.White
                                        ),
                                        elevation =
                                            CardDefaults.cardElevation(2.dp)
                                    ) {

                                        Column(
                                            modifier = Modifier.padding(16.dp)
                                        ) {

                                            Text(
                                                text = service.name,
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = navy
                                            )

                                            Spacer(modifier = Modifier.height(6.dp))

                                            Text(
                                                text = service.address,
                                                color = Color.Gray,
                                                fontSize = 13.sp
                                            )

                                            Spacer(modifier = Modifier.height(8.dp))

                                            Text(
                                                text = if (service.isOpen)
                                                    "Open" else "Closed",
                                                color = if (service.isOpen)
                                                    Color(0xFF238636) else Color.Red,
                                                fontWeight = FontWeight.Bold
                                            )

                                            Spacer(modifier = Modifier.height(8.dp))

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement =
                                                    Arrangement.spacedBy(4.dp),
                                                verticalAlignment =
                                                    Alignment.CenterVertically
                                            ) {

                                                TextButton(
                                                    onClick = {

                                                        operationError = ""

                                                        db.collection("services")
                                                            .document(service.id)
                                                            .update(
                                                                "open",
                                                                !service.isOpen
                                                            )
                                                            .addOnFailureListener {
                                                                    error ->
                                                                operationError =
                                                                    error.localizedMessage
                                                                        ?: "Status update failed."
                                                            }
                                                    }
                                                ) {
                                                    Text(
                                                        if (service.isOpen)
                                                            "Close" else "Open"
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
                                                    colors = ButtonDefaults
                                                        .textButtonColors(
                                                            contentColor = Color.Red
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

                // USERS TAB
            } else if (selectedTab == 1) {

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {

                    Text(
                        text = "Manage Users",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = navy
                    )

                    Text(
                        text = "Registered users from Firebase",
                        fontSize = 13.sp,
                        color = Color.Gray
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    when {

                        usersLoading -> {

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = blue)
                            }
                        }

                        usersError.isNotEmpty() -> {

                            Text(
                                text = usersError,
                                color = Color.Red
                            )
                        }

                        users.isEmpty() -> {

                            Text("No users found.")
                        }

                        else -> {

                            Text(
                                text = "${users.size} users found",
                                color = navy,
                                fontWeight = FontWeight.SemiBold
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement =
                                    Arrangement.spacedBy(12.dp)
                            ) {

                                items(
                                    items = users,
                                    key = { it.id }
                                ) { user ->

                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = Color.White
                                        ),
                                        elevation =
                                            CardDefaults.cardElevation(2.dp)
                                    ) {

                                        Column(
                                            modifier = Modifier.padding(16.dp)
                                        ) {

                                            Text(
                                                text = "Registered User",
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = navy
                                            )

                                            Spacer(modifier = Modifier.height(8.dp))

                                            Text(
                                                text = user.email,
                                                fontSize = 14.sp,
                                                color = Color.Gray
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TOKENS TAB
            } else {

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

                        Text(
                            text = "Token Management",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = navy
                        )

                        TextButton(
                            onClick = {
                                loadTokens()
                            },
                            enabled = !tokensLoading
                        ) {
                            Text("Refresh")
                        }
                    }

                    Text(
                        text = "Manage customer queue tokens",
                        fontSize = 13.sp,
                        color = Color.Gray
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (tokensError.isNotEmpty()) {

                        Text(
                            text = tokensError,
                            color = Color.Red,
                            fontSize = 13.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    when {

                        tokensLoading -> {

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {

                                Column(
                                    horizontalAlignment =
                                        Alignment.CenterHorizontally
                                ) {

                                    CircularProgressIndicator(color = blue)

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Text("Loading tokens...")
                                }
                            }
                        }

                        tokens.isEmpty() && tokensError.isEmpty() -> {

                            Text(
                                text = "No tokens found.",
                                color = Color.Gray
                            )
                        }

                        tokens.isEmpty() -> {

                            Text(
                                text = "Token data could not be loaded.",
                                color = Color.Gray
                            )
                        }

                        else -> {

                            Text(
                                text = "${tokens.size} tokens found",
                                color = navy,
                                fontWeight = FontWeight.SemiBold
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement =
                                    Arrangement.spacedBy(12.dp)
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
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = Color.White
                                        ),
                                        elevation =
                                            CardDefaults.cardElevation(2.dp)
                                    ) {

                                        Column(
                                            modifier = Modifier.padding(16.dp)
                                        ) {

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement =
                                                    Arrangement.SpaceBetween,
                                                verticalAlignment =
                                                    Alignment.CenterVertically
                                            ) {

                                                Text(
                                                    text = "Token #${token.number}",
                                                    fontSize = 18.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = navy
                                                )

                                                Surface(
                                                    shape = RoundedCornerShape(20.dp),
                                                    color = when {
                                                        isWaiting ->
                                                            Color(0xFFE4F5EA)

                                                        token.status.equals(
                                                            "CANCELLED",
                                                            true
                                                        ) ->
                                                            Color(0xFFFFE5E5)

                                                        else ->
                                                            Color(0xFFE8F0FE)
                                                    }
                                                ) {

                                                    Text(
                                                        text = token.status,
                                                        modifier = Modifier.padding(
                                                            horizontal = 12.dp,
                                                            vertical = 6.dp
                                                        ),
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = when {
                                                            isWaiting ->
                                                                Color(0xFF16804A)

                                                            token.status.equals(
                                                                "CANCELLED",
                                                                true
                                                            ) ->
                                                                Color.Red

                                                            else -> blue
                                                        }
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(12.dp))

                                            Text(
                                                text = "Service: ${token.serviceName}",
                                                color = navy,
                                                fontSize = 14.sp
                                            )

                                            Spacer(modifier = Modifier.height(5.dp))

                                            Text(
                                                text = "Date: ${token.date}",
                                                color = Color.Gray,
                                                fontSize = 13.sp
                                            )

                                            Spacer(modifier = Modifier.height(5.dp))

                                            Text(
                                                text = "Customer UID: ${token.uid}",
                                                color = Color.Gray,
                                                fontSize = 12.sp
                                            )

                                            Spacer(modifier = Modifier.height(5.dp))

                                            Text(
                                                text = "Channel: ${token.channel}",
                                                color = Color.Gray,
                                                fontSize = 13.sp
                                            )

                                            if (isWaiting) {

                                                Spacer(
                                                    modifier = Modifier.height(10.dp)
                                                )

                                                Button(
                                                    onClick = {
                                                        cancelToken(token)
                                                    },
                                                    enabled = !isCancelling,
                                                    modifier = Modifier.fillMaxWidth(),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = Color(0xFFD13B45)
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
        }

        // ADD SERVICE DIALOG
        if (showAddDialog) {

            AlertDialog(
                onDismissRequest = {
                    if (!isSaving) {
                        showAddDialog = false
                    }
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
                            label = {
                                Text("Service Name")
                            },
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
                            label = {
                                Text("Address")
                            },
                            singleLine = true,
                            enabled = !isSaving,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (formError.isNotEmpty()) {

                            Text(
                                text = formError,
                                color = Color.Red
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

        // EDIT SERVICE DIALOG
        val currentEditingService = editingService

        if (currentEditingService != null) {

            AlertDialog(
                onDismissRequest = {
                    if (!isSaving) {
                        editingService = null
                    }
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
                            label = {
                                Text("Service Name")
                            },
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
                            label = {
                                Text("Address")
                            },
                            singleLine = true,
                            enabled = !isSaving,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (formError.isNotEmpty()) {

                            Text(
                                text = formError,
                                color = Color.Red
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

        // DELETE SERVICE CONFIRMATION
        val currentDeletingService = deletingService

        if (currentDeletingService != null) {

            AlertDialog(
                onDismissRequest = {
                    if (!isSaving) {
                        deletingService = null
                    }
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
                            contentColor = Color.Red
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

