package com.example.qeasy_aashutosh

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LoginBody(
    isLoading: Boolean = false,
    error: String? = null,
    onSendOtpClick: (String) -> Unit = {},
    onForgotPasswordClick: () -> Unit = {}
) {
    var mobileNumber by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFD))
            .statusBarsPadding()
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(55.dp))
        Text("Welcome back", fontSize = 25.sp, fontWeight = FontWeight.W800, color = Color(0xFF172B43))
        Spacer(Modifier.height(4.dp))
        Text("Get updates for your queue, in one place.", fontSize = 13.sp, color = Color(0xFF607289))
        Spacer(Modifier.height(30.dp))
        Text("Mobile number", fontSize = 12.sp, fontWeight = FontWeight.W700, color = Color(0xFF172B43))
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = mobileNumber,
            onValueChange = { mobileNumber = it },
            placeholder = { Text("98XXXXXXXX") },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth()
        )
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(error, fontSize = 13.sp, color = Color(0xFFDC2626))
        }
        Spacer(Modifier.height(30.dp))
        Button(
            onClick = { onSendOtpClick(mobileNumber) },
            enabled = !isLoading,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3D85F1)),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(if (isLoading) "Please wait..." else "Send OTP", fontSize = 16.sp, fontWeight = FontWeight.W700)
        }
        Spacer(Modifier.height(16.dp))
        Text("We'll text you a 6-digit code. No password needed.", fontSize = 12.sp, color = Color(0xFF607289))
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onForgotPasswordClick) {
            Text("Forgot password?", fontSize = 13.sp, fontWeight = FontWeight.W700, color = Color(0xFF3D85F1))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun LoginPreview() {
    LoginBody()
}
