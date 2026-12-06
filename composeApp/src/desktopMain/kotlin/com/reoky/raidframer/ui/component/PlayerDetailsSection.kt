package com.reoky.raidframer.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.RadioButton
import androidx.compose.material.RadioButtonDefaults
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reoky.raidframer.core.database.LeadershipRole
import com.reoky.raidframer.core.definitions.SpecType
import com.reoky.raidframer.core.definitions.localizedDisplayNameRes
import com.reoky.raidframer.core.definitions.sortedByDisplayOrder
import com.reoky.raidframer.core.helpers.RFColors
import com.reoky.raidframer.core.helpers.factionHighlightColor
import com.reoky.raidframer.core.helpers.skillTreeIconPainterFor
import com.reoky.raidframer.core.model.Faction
import com.reoky.raidframer.core.model.PlayerCard
import org.jetbrains.compose.resources.stringResource
import raid_framer_desktop.composeapp.generated.resources.Res
import raid_framer_desktop.composeapp.generated.resources.player_details_leadership_role
import raid_framer_desktop.composeapp.generated.resources.player_details_title

@Composable
fun PlayerDetailsSection(card: PlayerCard, onLeadershipChange: (Int) -> Unit) {
  val faction = Faction.fromString(card.lastKnownFaction)
  val factionNameColor = factionHighlightColor(faction)
  val gearScore = card.lastKnownGearScore
  val gearFraction = ((gearScore - 10_000).toFloat() / 12_000f).coerceIn(0f, 1f)
  val gearScoreColor = when {
    gearScore <= 0 -> RFColors.gearUnknown
    gearScore < 10_000 -> RFColors.gearRed
    gearFraction < 0.25f -> lerp(RFColors.gearOrange, RFColors.gearYellow, gearFraction / 0.25f)
    gearFraction < 0.5f -> lerp(RFColors.gearYellow, RFColors.gearGreen, (gearFraction - 0.25f) / 0.25f)
    gearFraction < 0.75f -> lerp(RFColors.gearGreen, RFColors.gearBlue, (gearFraction - 0.5f) / 0.25f)
    else -> lerp(RFColors.gearBlue, RFColors.gearCyan, (gearFraction - 0.75f) / 0.25f)
  }
  val spec = SpecType.fromName(card.currentBuild)
  val skillTrees = spec?.takeUnless { it == SpecType.UNKNOWN }?.trees?.sortedByDisplayOrder().orEmpty()
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(12.dp)
  ) {
    Text(
      text = stringResource(Res.string.player_details_title),
      color = Color.White,
      fontWeight = FontWeight.Bold,
      fontSize = 18.sp,
      modifier = Modifier.padding(bottom = 8.dp)
    )

    Row(modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.weight(1f)) {
        DetailRow("Name", card.name, valueColor = factionNameColor)
        DetailRow("Faction", card.lastKnownFaction)
        DetailRow("Faction Status", card.lastKnownFactionStatus)
        DetailRow("Guild", card.lastKnownGuild.takeIf { it.isNotBlank() }?.let { "<$it>" } ?: "N/A")
        DetailRow(
          "Gear Score",
          if (gearScore <= 0) "Please Click on Player" else gearScore.toString(),
          valueColor = gearScoreColor
        )
        DetailRow("Current Role", stringResource(LeadershipRole.fromInt(card.leaderships).friendlyNameRes))
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(text = "Build:", color = Color.LightGray, fontSize = 13.sp)
          Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.End
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = spec?.takeUnless { it == SpecType.UNKNOWN }?.let { stringResource(it.localizedDisplayNameRes) } ?: card.currentBuild,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1
              )
              if (skillTrees.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                  skillTrees.forEach { tree ->
                    Image(
                      painter = skillTreeIconPainterFor(tree),
                      contentDescription = stringResource(tree.localizedDisplayNameRes),
                      modifier = Modifier.size(18.dp)
                    )
                  }
                }
              }
            }
          }
        }
      }

      Column(modifier = Modifier.weight(1f).padding(start = 16.dp)) {
        Text(
          text = stringResource(Res.string.player_details_leadership_role),
          color = Color.LightGray,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(bottom = 4.dp)
        )
        LeadershipSelector(
          currentLeadership = card.leaderships,
          onLeadershipChange = onLeadershipChange
        )
      }
    }
  }
}

@Composable
fun DetailRow(
  label: String,
  value: String,
  valueColor: Color = Color.White,
  verticalPadding: Dp = 2.dp
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = verticalPadding),
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(text = "$label:", color = Color.LightGray, fontSize = 13.sp)
    Text(text = value, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
fun LeadershipSelector(currentLeadership: Int, onLeadershipChange: (Int) -> Unit) {
  FlowRow(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp)
  ) {
    LeadershipRole.entries.forEach { leadershipRole ->
      Row(
        modifier = Modifier
          .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        RadioButton(
          selected = currentLeadership == leadershipRole.value,
          onClick = { onLeadershipChange(leadershipRole.value) },
          colors = RadioButtonDefaults.colors(
            selectedColor = RFColors.AccentRed,
            unselectedColor = Color.Gray
          )
        )
        Text(
          text = stringResource(leadershipRole.friendlyNameRes),
          color = if (currentLeadership == leadershipRole.value) RFColors.AccentRed else Color.LightGray,
          fontSize = 11.sp
        )
      }
    }
  }
}

