package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Tournament
import com.example.data.model.TournamentStatus
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextMuted

/**
 * Compact 3-stage esports flow indicator for Clash Squad custom rooms:
 * 1. Opponent Joined -> 2. ID & Pass Unlocked -> 3. Match Proof
 */
@Composable
fun CsMatchStageStrip(
    tournament: Tournament,
    myProofSubmitted: Boolean = false,
    mySettled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val opponentJoined = tournament.joinedCount >= 2L
    val credsUnlocked = tournament.roomRevealed
    val proofDone = myProofSubmitted || mySettled || tournament.parsedStatus == TournamentStatus.COMPLETED

    Surface(
        color = CarbonSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderSteel.copy(alpha = 0.85f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("cs_stage_strip_${tournament.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StageNode(
                label = if (opponentJoined) "Opponent" else "Waiting",
                done = opponentJoined,
                active = !opponentJoined,
                icon = if (opponentJoined) Icons.Default.Check else Icons.Default.Person,
                activeColor = SolarAmber
            )
            StageConnector(completed = opponentJoined)
            StageNode(
                label = if (credsUnlocked) "ID/Pass Live" else if (opponentJoined) "ID/Pass Open" else "Locked",
                done = credsUnlocked,
                active = opponentJoined && !credsUnlocked,
                icon = when {
                    credsUnlocked -> Icons.Default.Check
                    opponentJoined -> Icons.Default.Key
                    else -> Icons.Default.Lock
                },
                activeColor = TacticalCyan
            )
            StageConnector(completed = credsUnlocked)
            StageNode(
                label = if (proofDone) "Proof Sent" else if (credsUnlocked) "Match Proof" else "Proof",
                done = proofDone,
                active = credsUnlocked && !proofDone,
                icon = if (proofDone) Icons.Default.Verified else if (credsUnlocked) Icons.Default.Verified else Icons.Default.Lock,
                activeColor = EmeraldWin
            )
        }
    }
}

@Composable
private fun StageNode(
    label: String,
    done: Boolean,
    active: Boolean,
    icon: ImageVector,
    activeColor: Color
) {
    val tint = when {
        done -> EmeraldWin
        active -> activeColor
        else -> TextMuted
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = if (done || active) 0.18f else 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(11.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = if (done || active) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.StageConnector(completed: Boolean) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(2.dp)
            .clip(RoundedCornerShape(1.dp))
            .background(if (completed) EmeraldWin.copy(alpha = 0.7f) else BorderSteel)
    )
}
