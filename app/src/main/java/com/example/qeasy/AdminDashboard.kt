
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

@Composable
fun AdminDashboard() {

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

    var servicesLoading by remember {
        mutableStateOf(true)
    }

    var usersLoading by remember {
        mutableStateOf(true)
    }

    var servicesError by remember {
        mutableStateOf("")
    }

    var usersError by remember {
        mutableStateOf("")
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

    // Form fields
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

    // Firebase real-time listeners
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

            // Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(navy)
                    .padding(20.dp)
            ) {

                Text(
                    text = "QEasy",
                    color = Color.White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(
                    modifier = Modifier.height(12.dp)
                )

                Text(
                    text = "Admin Dashboard",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Manage services and users",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 14.sp
                )
            }

            // Navigation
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

                    Spacer(
                        modifier = Modifier.height(12.dp)
                    )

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
                        Spacer(
                            modifier = Modifier.height(8.dp)
                        )

                        Text(
                            text = operationError,
                            color = Color.Red,
                            fontSize = 13.sp
                        )
                    }

                    Spacer(
                        modifier = Modifier.height(12.dp)
                    )

                    when {

                        servicesLoading -> {

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = blue
                                )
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

                            Spacer(
                                modifier = Modifier.height(10.dp)
                            )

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

                                            Spacer(
                                                modifier = Modifier.height(6.dp)
                                            )

                                            Text(
                                                text = service.address,
                                                color = Color.Gray,
                                                fontSize = 13.sp
                                            )

                                            Spacer(
                                                modifier = Modifier.height(8.dp)
                                            )

                                            Text(
                                                text = if (service.isOpen)
                                                    "Open"
                                                else
                                                    "Closed",
                                                color = if (service.isOpen)
                                                    Color(0xFF238636)
                                                else
                                                    Color.Red,
                                                fontWeight = FontWeight.Bold
                                            )

                                            Spacer(
                                                modifier = Modifier.height(8.dp)
                                            )

                                            // Service actions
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
                                                            "Close"
                                                        else
                                                            "Open"
                                                    )
                                                }

                                                TextButton(
                                                    onClick = {
                                                        serviceName = service.name
                                                        serviceAddress =
                                                            service.address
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

            } else {

                // USERS TAB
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

                    Spacer(
                        modifier = Modifier.height(16.dp)
                    )

                    when {

                        usersLoading -> {

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = blue
                                )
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

                            Spacer(
                                modifier = Modifier.height(12.dp)
                            )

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

                                            Spacer(
                                                modifier = Modifier.height(8.dp)
                                            )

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

                        Spacer(
                            modifier = Modifier.height(10.dp)
                        )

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

                            if (serviceName.isBlank() ||
                                serviceAddress.isBlank()
                            ) {
                                formError =
                                    "Please fill in both fields."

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

                                        formError =
                                            error.localizedMessage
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

                        Spacer(
                            modifier = Modifier.height(10.dp)
                        )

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

                            if (serviceName.isBlank() ||
                                serviceAddress.isBlank()
                            ) {
                                formError =
                                    "Please fill in both fields."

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

                                        formError =
                                            error.localizedMessage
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

        // DELETE CONFIRMATION DIALOG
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

                                    operationError =
                                        error.localizedMessage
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
