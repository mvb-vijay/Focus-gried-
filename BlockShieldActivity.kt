package com.focusguard.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusguard.app.data.BlockRepository
import kotlinx.coroutines.delay

class BlockShieldActivity : ComponentActivity() {

    companion object {
        const val EXTRA_BLOCKED_PACKAGE = "blocked_package"
        const val EXTRA_SCHEDULE_LABEL = "schedule_label"
        const val EXTRA_SCHEDULE_TIME = "schedule_time"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val blockedPkg = intent.getStringExtra(EXTRA_BLOCKED_PACKAGE) ?: ""
        val scheduleLabel = intent.getStringExtra(EXTRA_SCHEDULE_LABEL) ?: "Focus Schedule"
        val scheduleTime = intent.getStringExtra(EXTRA_SCHEDULE_TIME) ?: ""
        val appName = runCatching {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(blockedPkg, 0)).toString()
        }.getOrDefault(blockedPkg)

        val repository = BlockRepository(this)

        setContent {
            BackHandler { finish() }

            var bypassCountdownActive by remember { mutableStateOf(false) }
            var secondsRemaining by remember { mutableIntStateOf(15) }

            LaunchedEffect(bypassCountdownActive) {
                if (bypassCountdownActive) {
                    secondsRemaining = 15
                    while (secondsRemaining > 0) {
                        delay(1000L)
                        secondsRemaining--
                    }
                    repository.grantEmergencyBypass(blockedPkg, durationMinutes = 15)
                    packageManager.getLaunchIntentForPackage(blockedPkg)?.let { startActivity(it) }
                    finish()
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0F172A)),
                color = Color(0xFF0F172A)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Blocked",
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "$appName is Blocked",
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Active Rule: $scheduleLabel ($scheduleTime)",
                        color = Color(0xFF94A3B8),
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(36.dp))

                    Button(
                        onClick = { finish() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7))
                    ) {
                        Text("Stay Focused & Exit", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    if (!bypassCountdownActive) {
                        TextButton(onClick = { bypassCountdownActive = true }) {
                            Text(
                                text = "Emergency Bypass (15 min access)",
                                color = Color(0xFFF59E0B),
                                fontSize = 14.sp
                            )
                        }
                    } else {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Unlocking in ${secondsRemaining}s...",
                                    color = Color(0xFFFBBF24),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Pause and confirm you truly need this app right now.",
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                TextButton(onClick = { bypassCountdownActive = false }) {
                                    Text("Cancel Bypass", color = Color(0xFF38BDF8))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
