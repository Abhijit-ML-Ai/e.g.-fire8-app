package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.PrivateSupportPreferences

/**
 * Private player support card (WhatsApp / Messenger direct private talk — NO AI bot for users).
 * Never displays any private Admin phone number publicly on screen.
 */
@Composable
fun PrivateSupportCard(
    profile: UserProfile?,
    onOpenPrivateTicket: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val supportWhatsApp = remember { PrivateSupportPreferences.getSupportWhatsApp(context) }
    val supportMessenger = remember { PrivateSupportPreferences.getSupportMessenger(context) }
    val hasWhatsApp = supportWhatsApp.isNotBlank()
    val hasMessenger = supportMessenger.isNotBlank()

    val greetingText = remember(profile?.inGameName, profile?.ffUid) {
        buildString {
            append("Hello Fire8 Support! I need private help.")
            val ign = profile?.inGameName?.trim().orEmpty()
            val uid = profile?.ffUid?.trim().orEmpty()
            if (ign.isNotBlank()) append(" IGN: $ign")
            if (uid.isNotBlank()) append(" UID: $uid")
        }
    }

    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("private_support_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = EmeraldWin.copy(alpha = 0.16f),
                        shape = CircleShape,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.SupportAgent,
                                contentDescription = "Fire8 Private Support",
                                tint = EmeraldWin,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "PRIVATE SUPPORT",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Direct private talk via WhatsApp or Messenger",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                StatusBadge("PRIVATE", EmeraldWin)
            }

            if (hasWhatsApp || hasMessenger) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (hasWhatsApp) {
                        Button(
                            onClick = {
                                val opened = PrivateSupportPreferences.openWhatsAppWithMessage(
                                    context = context,
                                    rawPhone = supportWhatsApp,
                                    message = greetingText
                                )
                                if (!opened) {
                                    onShowMessage("WhatsApp could not be opened on this device.")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldWin,
                                contentColor = ObsidianBg
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("support_whatsapp_private_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "WhatsApp",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (hasMessenger) {
                        Button(
                            onClick = {
                                val opened = PrivateSupportPreferences.openMessengerChat(
                                    context = context,
                                    rawUrlOrHandle = supportMessenger
                                )
                                if (!opened) {
                                    onShowMessage("Messenger could not be opened on this device.")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TacticalCyan,
                                contentColor = ObsidianBg
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("support_messenger_private_button")
                        ) {
                            Icon(Icons.Default.Forum, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Messenger",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "Message our team privately for deposit, withdrawal, or room support.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            OutlinedButton(
                onClick = onOpenPrivateTicket,
                border = BorderStroke(1.dp, if (hasWhatsApp || hasMessenger) BorderSteel else SolarAmber.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = if (hasWhatsApp || hasMessenger) TextPrimary else SolarAmber
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("support_private_message_button")
            ) {
                Icon(Icons.Default.ConfirmationNumber, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Send Private Support Message",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
