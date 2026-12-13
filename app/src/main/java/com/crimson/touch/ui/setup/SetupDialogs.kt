package com.crimson.touch.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.crimson.touch.core.model.deriveRepositoryName
import com.crimson.touch.core.model.normalizeRepositoryUrl
import eu.kanade.tachiyomi.network.DohProvider
import com.crimson.touch.ui.theme.Muted
import com.crimson.touch.ui.theme.Silver
import com.crimson.touch.ui.theme.SilverBright

@Composable
internal fun QualitySelectionDialog(current: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().wrapContentHeight().clip(RoundedCornerShape(20.dp))
                .border(1.dp, Color(0xFF262930), RoundedCornerShape(20.dp)),
            color = Color(0xFF000000),
        ) {
            Column(Modifier.padding(20.dp)) {
                Text("Download Quality", color = SilverBright, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(14.dp))
                listOf("720p", "1080p", "Best").forEach { quality ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(quality); onDismiss() }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(quality, color = if (quality == current) SilverBright else Silver, fontSize = 15.sp, fontWeight = if (quality == current) FontWeight.Bold else FontWeight.Normal)
                        RadioButton(selected = quality == current, onClick = { onSelect(quality); onDismiss() }, colors = RadioButtonDefaults.colors(selectedColor = SilverBright, unselectedColor = Muted))
                    }
                }
            }
        }
    }
}

@Composable
internal fun DnsSelectionDialog(
    currentProvider: DohProvider,
    onSelect: (DohProvider) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().wrapContentHeight().clip(RoundedCornerShape(20.dp))
                .border(1.dp, Color(0xFF262930), RoundedCornerShape(20.dp)),
            color = Color(0xFF000000),
        ) {
            Column(Modifier.padding(20.dp)) {
                Text("DNS-over-HTTPS", color = SilverBright, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Choose an encrypted DNS provider for Crimson Touch's shared network clients. The provider is bootstrapped by IP, so its own hostname does not depend on your current DNS.",
                    color = Muted,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
                Spacer(Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    DohProvider.entries.forEach { provider ->
                        val selected = provider == currentProvider
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(if (selected) Color(0xFF17191F) else Color(0xFF101116))
                                .border(1.dp, if (selected) Color(0xFF555B67) else Color(0xFF262930), RoundedCornerShape(14.dp))
                                .clickable {
                                    if (!selected) onSelect(provider)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(provider.displayName, color = if (selected) SilverBright else Silver, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(provider.description, color = Muted, fontSize = 10.sp, lineHeight = 14.sp)
                            }
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    if (!selected) onSelect(provider)
                                    onDismiss()
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = SilverBright, unselectedColor = Muted),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "If encrypted DNS is unavailable, lookups fall back to Android DNS. Changing providers saves the choice and restarts the app so existing clients use it.",
                    color = Muted,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 11.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = SilverBright,
                        contentColor = Color.Black,
                    ),
                ) { Text("Done", fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
internal fun AddExtensionSourceDialog(
    initialUrl: String = "",
    onAddSource: (url: String, name: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember { mutableStateOf(initialUrl) }
    var errorText by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight()
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, Color(0xFF262930), RoundedCornerShape(24.dp)),
            color = Color(0xFF000000),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text(
                    text = "Add Extension Source",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "Add a repository to discover and install extensions.",
                    color = Color(0xFF9EA3AE),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )

                Spacer(Modifier.height(22.dp))

                Text(
                    text = "Repository URL",
                    color = Color(0xFFF1F2F3),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        errorText = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = "username/repository/branch",
                            color = Color(0xFF525660),
                            fontSize = 14.sp,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = Color.White,
                        focusedContainerColor = Color(0xFF000000),
                        unfocusedContainerColor = Color(0xFF000000),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Color.White,
                    )
                )

                Spacer(Modifier.height(18.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, Color(0xFF22252C), RoundedCornerShape(16.dp)),
                    color = Color(0xFF13151A),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            text = "Examples",
                            color = Color(0xFFF1F2F3),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )

                        Spacer(Modifier.height(10.dp))

                        Text(
                            text = "username/repository/branch",
                            color = Color(0xFF8E939E),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = "https://raw.githubusercontent.com/username\n/repository/branch/index.min.json",
                            color = Color(0xFF8E939E),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "Supported: JSON • Protocol Buffers",
                    color = Color(0xFF8E939E),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )

                if (errorText != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = errorText!!,
                        color = Color(0xFFFF6B6B),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }

                Spacer(Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Cancel",
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        color = SilverBright,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )

                    Spacer(Modifier.width(12.dp))

                    Box(
                        modifier = Modifier
                            .height(46.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable {
                                val normalized = normalizeRepositoryUrl(input)
                                if (normalized.isBlank()) {
                                    errorText = "Please enter a repository URL."
                                } else {
                                    val name = deriveRepositoryName(normalized)
                                    onAddSource(normalized, name)
                                    onDismiss()
                                }
                            }
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Add Source",
                            color = Color(0xFF000000),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CustomRepoDialog(currentUrl: String, onSave: (String, String) -> Unit, onDismiss: () -> Unit) {
    AddExtensionSourceDialog(
        initialUrl = currentUrl,
        onAddSource = { url, name -> onSave(url, name) },
        onDismiss = onDismiss
    )
}
