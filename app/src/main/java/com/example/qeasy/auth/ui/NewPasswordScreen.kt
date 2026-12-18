package com.example.qeasy.auth.ui

import com.example.qeasy.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Last step: the user picks a new password after the email code was accepted.
@Composable
fun NewPasswordBody(
    isLoading: Boolean = false,
    error: String? = null,
    onSaveClick: (password: String, confirm: String) -> Unit = { _, _ -> },
    onBackClick: () -> Unit = {}
) {
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFAFAFC))
            .statusBarsPadding()
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        Box(
            modifier = Modifier
                .size(44.dp)
                .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(12.dp))
                .background(Color.White, RoundedCornerShape(12.dp))
                .clickable { onBackClick() }
                .padding(10.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.back),
                contentDescription = "Back",
                modifier = Modifier.fillMaxSize(),
                tint = Color(0xFF111827)
            )
        }
        Spacer(Modifier.height(32.dp))
        Text("Set a new password", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
        Spacer(Modifier.height(8.dp))
        Text("Use at least 8 characters.", fontSize = 14.sp, color = Color(0xFF6B7280))
        Spacer(Modifier.height(28.dp))

        Text("New password", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF111827))
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        Text("Confirm password", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF111827))
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = confirm,
            onValueChange = { confirm = it },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )

        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(error, fontSize = 13.sp, color = Color(0xFFDC2626))
        }
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = { onSaveClick(password, confirm) },
            enabled = !isLoading,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4385F5)),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(if (isLoading) "Please wait..." else "Save password", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

// Shown after the password was changed.
@Composable
fun PasswordChangedBody(onBackToLoginClick: () -> Unit = {}) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFAFAFC))
            .statusBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(120.dp))
        Text("Password updated", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
        Spacer(Modifier.height(8.dp))
        Text("You can now log in with your new password.", fontSize = 14.sp, color = Color(0xFF6B7280))
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = onBackToLoginClick,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4385F5)),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Back to Log in", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun NewPasswordPreview() {
    NewPasswordBody()
}

@Preview(showBackground = true)
@Composable
fun PasswordChangedPreview() {
    PasswordChangedBody()
}
