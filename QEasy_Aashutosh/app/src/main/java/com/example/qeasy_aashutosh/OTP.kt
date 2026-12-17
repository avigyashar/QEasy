package com.example.qeasy_aashutosh

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

class OTP : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { OTPBody() }
    }
}

@Composable
fun OTPBody(
    sentTo: String = "+97798XXXXXXXX",
    title: String = "Verify OTP",
    resendSeconds: Int = 30,
    isLoading: Boolean = false,
    error: String? = null,
    resendKey: Int = 0,
    onVerifyClick: (String) -> Unit = {},
    onResendClick: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    var otpCode by rememberSaveable { mutableStateOf("") }
    var secondsRemaining by remember { mutableIntStateOf(resendSeconds) }

    LaunchedEffect(resendKey) {
        secondsRemaining = resendSeconds
        while (secondsRemaining > 0) {
            delay(1000)
            secondsRemaining--
        }
    }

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
        Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
        Spacer(Modifier.height(8.dp))
        Text("Enter the 6-digit code we sent to", fontSize = 14.sp, color = Color(0xFF6B7280))
        Text(sentTo, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
        Spacer(Modifier.height(28.dp))

        // One hidden text field drawn as 6 boxes, so typing, deleting and pasting all work.
        BasicTextField(
            value = otpCode,
            onValueChange = { input -> otpCode = input.filter { it.isDigit() }.take(6) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            decorationBox = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(6) { index ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .background(Color.White, RoundedCornerShape(10.dp))
                                .border(
                                    width = if (index == otpCode.length) 2.dp else 1.dp,
                                    color = if (index == otpCode.length) Color(0xFF3B82F6) else Color(0xFFE5E7EB),
                                    shape = RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = otpCode.getOrNull(index)?.toString() ?: "",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF111827)
                            )
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(error, fontSize = 13.sp, color = Color(0xFFDC2626))
        }
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = { onVerifyClick(otpCode) },
            enabled = !isLoading && otpCode.length == 6,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4385F5)),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(if (isLoading) "Please wait..." else "Verify", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(12.dp))
        TextButton(
            onClick = {
                otpCode = ""
                onResendClick()
            },
            enabled = !isLoading && secondsRemaining == 0,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(if (secondsRemaining == 0) "Resend OTP" else "Resend in ${secondsRemaining}s")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun OTPPreview() {
    OTPBody()
}
