
package com.example.qeasy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class AdminService(
    val name: String,
    val department: String,
    val waitingCount: Int,
    val isOpen: Boolean = true
)

data class AdminUser(
    val name: String,
    val email: String,
    val phone: String
)

@Composable
fun AdminDashboard() {

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }

    var newServiceName by remember { mutableStateOf("") }
    var newDepartment by remember { mutableStateOf("") }

    val services = remember {
        mutableStateListOf(
            AdminService("Hospital OPD", "Healthcare", 8),
            AdminService("Bank Counter", "Banking", 4),
            AdminService("Ward Office", "Government Services", 0)
        )
    }

    val users = remember {
        mutableStateListOf(
            AdminUser(
                "Aarav Sharma",
                "aarav@example.com",
                "9800000001"
            ),
            AdminUser(
                "Sita Karki",
                "sita@example.com",
                "9800000002"
            ),
            AdminUser(
                "Rohan Thapa",
                "rohan@example.com",
                "9800000003"
            )
        )
    }

    val navy = Color(0xFF19365F)
    val backgroundColor = Color(0xFFF3F6FB)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {

        // Dashboard Header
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

            Spacer(modifier = Modifier.height(12.dp))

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

        // Navigation Tabs
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.White,
            contentColor = navy
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Services") }
            )

            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Users") }
            )
        }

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

                Spacer(modifier = Modifier.height(12.dp))

                // New Service Name and Add Service
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newServiceName,
                        onValueChange = { newServiceName = it },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                "New Service Name",
                                fontSize = 13.sp
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp)
                    )

                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = navy
                        ),
                        contentPadding = PaddingValues(
                            horizontal = 10.dp,
                            vertical = 12.dp
                        )
                    ) {
                        Text("+ Add Service", fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(
                        services,
                        key = { _, service -> service.name }
                    ) { index, service ->

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color.White
                            ),
                            elevation = CardDefaults.cardElevation(2.dp)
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

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = service.department,
                                    fontSize = 13.sp,
                                    color = Color.Gray
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement =
                                        Arrangement.SpaceBetween,
                                    verticalAlignment =
                                        Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${service.waitingCount} Waiting",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFF9800)
                                    )

                                    Text(
                                        text = if (service.isOpen)
                                            "Open" else "Closed",
                                        color = if (service.isOpen)
                                            Color(0xFF238636)
                                        else Color.Red,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    color = Color(0xFFEEEEEE)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement =
                                        Arrangement.SpaceBetween
                                ) {
                                    TextButton(
                                        onClick = {
                                            services[index] =
                                                service.copy(
                                                    isOpen = !service.isOpen
                                                )
                                        }
                                    ) {
                                        Text(
                                            if (service.isOpen)
                                                "Close" else "Open"
                                        )
                                    }

                                    TextButton(
                                        onClick = {
                                            services.removeAt(index)
                                        }
                                    ) {
                                        Text(
                                            "Remove",
                                            color = Color.Red
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

        } else {

            // Users Section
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

                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(
                        users,
                        key = { _, user -> user.email }
                    ) { _, user ->

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color.White
                            ),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp)
                            ) {

                                Text(
                                    text = user.name,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = navy
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = user.email,
                                    fontSize = 14.sp,
                                    color = Color.Gray
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = user.phone,
                                    fontSize = 14.sp,
                                    color = Color.Gray
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "Active",
                                    color = Color(0xFF238636),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Service Dialog
    if (showAddDialog) {

        AlertDialog(
            onDismissRequest = {
                showAddDialog = false
            },

            title = {
                Text("Add New Service")
            },

            text = {
                Column {
                    OutlinedTextField(
                        value = newServiceName,
                        onValueChange = {
                            newServiceName = it
                        },
                        label = {
                            Text("Service Name")
                        },
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = newDepartment,
                        onValueChange = {
                            newDepartment = it
                        },
                        label = {
                            Text("Department")
                        },
                        singleLine = true
                    )
                }
            },

            confirmButton = {
                Button(
                    onClick = {
                        if (
                            newServiceName.isNotBlank() &&
                            newDepartment.isNotBlank()
                        ) {
                            services.add(
                                AdminService(
                                    name = newServiceName.trim(),
                                    department = newDepartment.trim(),
                                    waitingCount = 0
                                )
                            )

                            newServiceName = ""
                            newDepartment = ""
                            showAddDialog = false
                        }
                    }
                ) {
                    Text("Add")
                }
            },

            dismissButton = {
                TextButton(
                    onClick = {
                        showAddDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
