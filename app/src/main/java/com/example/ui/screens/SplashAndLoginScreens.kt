package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.GlassButton
import com.example.ui.components.SplashGradientShell
import com.example.ui.theme.LightInk
import com.example.ui.theme.SplashLogoBlue

@Composable
fun SplashScreen(
    showAdminPasswordBox: Boolean,
    adminPasswordError: String,
    onStartClick: () -> Unit,
    onAdminToggleClick: () -> Unit,
    onSubmitAdminPassword: (String) -> Unit
) {
    val pulse = rememberInfiniteTransition(label = "start_pulse")
    val startScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "start_scale"
    )
    var adminPassword by remember { mutableStateOf("") }

    SplashGradientShell {
        GlassButton(
            onClick = onStartClick,
            containerColor = SplashLogoBlue,
            contentColor = Color.White,
            cornerRadius = 99.dp,
            glowShadow = true,
            testTag = "start_button",
            modifier = Modifier
                .graphicsLayer {
                    scaleX = startScale
                    scaleY = startScale
                }
                .padding(horizontal = 4.dp)
        ) {
            Text(
                text = stringResource(R.string.action_start),
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                modifier = Modifier.padding(horizontal = 34.dp, vertical = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (!showAdminPasswordBox) {
            GlassButton(
                onClick = onAdminToggleClick,
                containerColor = SplashLogoBlue,
                contentColor = Color.White,
                cornerRadius = 99.dp,
                glowShadow = true,
                testTag = "admin_gear_button"
            ) {
                Text(
                    text = stringResource(R.string.admin_button),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 2.dp)
                )
            }
        } else {
            OutlinedTextField(
                value = adminPassword,
                onValueChange = { if (it.length <= 8) adminPassword = it },
                placeholder = { Text(stringResource(R.string.admin_password_placeholder)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        onSubmitAdminPassword(adminPassword)
                        adminPassword = ""
                    }
                ),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedTextColor = LightInk,
                    unfocusedTextColor = LightInk,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_password_input")
            )
            if (adminPasswordError.isNotEmpty()) {
                Text(
                    text = adminPasswordError,
                    color = Color(0xFFFFD0D0),
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            GlassButton(
                onClick = {
                    onSubmitAdminPassword(adminPassword)
                    adminPassword = ""
                },
                containerColor = SplashLogoBlue,
                contentColor = Color.White,
                cornerRadius = 99.dp,
                glowShadow = true,
                testTag = "admin_enter_button"
            ) {
                Text(
                    text = stringResource(R.string.admin_enter),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.splash_team),
            color = Color.White,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
            letterSpacing = 3.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun LoginScreen(
    loginError: String,
    onSubmitLogin: (name: String, pin: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var name by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }

    SplashGradientShell {
        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= 30) name = it },
            placeholder = { Text(stringResource(R.string.login_name_placeholder)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedTextColor = LightInk,
                unfocusedTextColor = LightInk,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_name_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = pin,
            onValueChange = { pin = it },
            placeholder = { Text(stringResource(R.string.login_pin_placeholder)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { onSubmitLogin(name, pin) }
            ),
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedTextColor = LightInk,
                unfocusedTextColor = LightInk,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_pin_input")
        )

        if (loginError.isNotEmpty()) {
            Text(
                text = loginError,
                color = Color(0xFFFFD0D0),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        GlassButton(
            onClick = { onSubmitLogin(name, pin) },
            containerColor = SplashLogoBlue,
            contentColor = Color.White,
            cornerRadius = 99.dp,
            glowShadow = true,
            testTag = "login_submit_button"
        ) {
            Text(
                text = stringResource(R.string.login_submit),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.login_note),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f),
            textAlign = TextAlign.Center
        )
    }
}
