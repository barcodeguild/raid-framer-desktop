package com.reoky.raidframer.ui.export

import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import com.reoky.raidframer.core.definitions.SkillTreeType
import com.reoky.raidframer.core.definitions.SpecType
import com.reoky.raidframer.core.helpers.RFColors
import com.reoky.raidframer.core.helpers.skillTreeIconAsset
import com.reoky.raidframer.core.helpers.factionHighlightColor
import com.reoky.raidframer.core.helpers.humanReadableAbbreviation
import com.reoky.raidframer.core.interactor.PlayerCacheInteractor
import com.reoky.raidframer.core.model.Faction
import com.reoky.raidframer.core.model.PlayerCard
import com.reoky.raidframer.core.model.pvpPerformancePoints
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Data
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.svg.SVGDOM
import raid_framer_desktop.composeapp.generated.resources.Res
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.GradientPaint
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.imageio.ImageIO
import kotlin.math.max

internal object SkillBreakdownPngRenderer {
  private const val WIDTH = 2400
  private const val MARGIN = 36
  private const val GAP = 16
  private const val HEADER_HEIGHT = 142
  private const val PLAYER_COLUMNS = 5
  private val background = Color(0xFF101216.toInt())
  private val cardBackground = Color(RFColors.CardBackground.red.toIntRgb(), RFColors.CardBackground.green.toIntRgb(), RFColors.CardBackground.blue.toIntRgb(), 204)
  private val cardBorder = Color(RFColors.CardBorder.red.toIntRgb(), RFColors.CardBorder.green.toIntRgb(), RFColors.CardBorder.blue.toIntRgb(), 128)
  private val skillTreeImages = ConcurrentHashMap<SkillTreeType, BufferedImage?>()
  private val factionEmblems = ConcurrentHashMap<Faction, BufferedImage?>()
  private val primary = Color(RFColors.TextPrimary.toArgb(), true)
  private val secondary = Color(RFColors.TextSecondary.toArgb(), true)
  private val tertiary = Color(RFColors.TextTertiary.toArgb(), true)
  private val neutralDivider = Color(0xFF303030.toInt())
  private val damage = Color(RFColors.dpsOrange.toArgb(), true)
  private val heals = Color(RFColors.healsGreen.toArgb(), true)
  private val cc = Color(RFColors.ccCyan.toArgb(), true)
  private val categoryColors = listOf(damage, heals, cc)

  fun renderPlayers(
    players: List<PlayerCard>,
    playerLimit: Int,
    spellLimit: Int,
    strings: List<String>,
    sessionTitle: String,
    sessionStart: Long
  ): BufferedImage {
    val ranked = players.asSequence()
      .filter { it.isRealPlayer && (it.sessionDamageTotal > 0 || it.sessionHealTotal > 0 || it.sessionCCTotal > 0) }
      .sortedByDescending { it.pvpPerformancePoints() }
      .take(playerLimit.coerceIn(1, 100))
      .toList()
    val visibleSpellCount = spellLimit.coerceIn(1, 50)
    val cardWidth = (WIDTH - MARGIN * 2 - GAP * (PLAYER_COLUMNS - 1)) / PLAYER_COLUMNS
    val cards = ranked.mapIndexed { index, player ->
      val groups = sections(player, visibleSpellCount)
      val height = playerCardHeight(groups, visibleSpellCount)
      PlayerExportCard(index + 1, player, groups, factionColor(Faction.fromString(player.lastKnownFaction)), height)
    }
    val columns = IntArray(PLAYER_COLUMNS) { HEADER_HEIGHT }
    cards.forEach { card ->
      val column = columns.indices.minByOrNull { columns[it] } ?: 0
      card.x = MARGIN + column * (cardWidth + GAP)
      card.y = columns[column]
      columns[column] += card.height + GAP
    }
    val height = (columns.maxOrNull() ?: HEADER_HEIGHT) + MARGIN
    val image = newImage(height)
    val g = image.createGraphics()
    setup(g)
    drawHeader(
      g,
      strings[15],
      "${strings[4]}: ${ranked.size} · ${strings[5]}: $visibleSpellCount",
      sessionTitle,
      sessionStart
    )
    cards.forEach { card ->
      drawPlayerCard(g, card, cardWidth, strings, visibleSpellCount)
    }
    g.dispose()
    return image
  }

  fun renderFactions(
    totals: Map<PlayerCacheInteractor.SkillBreakdownMetric, List<PlayerCacheInteractor.SkillFactionTotals>>,
    spellLimit: Int,
    strings: List<String>,
    sessionTitle: String,
    sessionStart: Long
  ): BufferedImage {
    val maxRows = spellLimit.coerceIn(1, 50)
    val metricValues = PlayerCacheInteractor.SkillBreakdownMetric.entries.map { metric ->
      metric to totals[metric].orEmpty()
    }
    val sectionGap = 18
    val columnGap = 14
    val contentWidth = WIDTH - MARGIN * 2
    val cardColumns = 5
    val cardWidth = (contentWidth - columnGap * (cardColumns - 1)) / cardColumns
    val cardHeight = 82
    val cardsPerRow = cardColumns
    val sectionHeaderHeight = 46
    val gridRows = (maxRows + cardsPerRow - 1) / cardsPerRow
    val sectionHeight = sectionHeaderHeight + gridRows * (cardHeight + 10) + 12
    val imageHeight = HEADER_HEIGHT + metricValues.size * sectionHeight + (metricValues.size - 1) * sectionGap + MARGIN
    val image = newImage(imageHeight)
    val g = image.createGraphics()
    setup(g)
    drawHeader(
      g,
      strings[7],
      "${strings[12]} · ${strings[13]} · ${strings[14]}",
      sessionTitle,
      sessionStart
    )
    val factions = listOf(
      Triple(strings[8], Faction.HARANYA, { row: PlayerCacheInteractor.SkillFactionTotals -> row.haranya }),
      Triple(strings[9], Faction.NUIA, { row: PlayerCacheInteractor.SkillFactionTotals -> row.nuia }),
      Triple(strings[10], Faction.PIRATE, { row: PlayerCacheInteractor.SkillFactionTotals -> row.pirate })
    ).map { (label, faction, amountFor) -> Triple(label, factionColor(faction), amountFor) }

    metricValues.forEachIndexed { sectionIndex, (metric, rows) ->
      val sectionY = HEADER_HEIGHT + sectionIndex * (sectionHeight + sectionGap)
      val metricAccent = metricColor(metric)
      drawLegendMarker(g, MARGIN, sectionY + 19, metricAccent)
      drawText(g, metricLabel(metric, strings), MARGIN + 14, sectionY + 30, 21, metricAccent, bold = true)

      val rankedSpells = rows.asSequence()
        .filter { it.haranya > 0L || it.nuia > 0L || it.pirate > 0L }
        .sortedByDescending { it.haranya + it.nuia + it.pirate }
        .take(maxRows)
        .toList()
      rankedSpells.forEachIndexed { spellIndex, row ->
        val column = spellIndex % cardColumns
        val gridRow = spellIndex / cardColumns
        val cardX = MARGIN + column * (cardWidth + columnGap)
        val cardY = sectionY + sectionHeaderHeight + gridRow * (cardHeight + 10)
        drawCard(g, cardX, cardY, cardWidth, cardHeight)
        drawText(g, row.spell.take(40), cardX + 12, cardY + 19, 13, primary, bold = true)

        val amounts = listOf(row.haranya, row.nuia, row.pirate)
        val maxAmount = amounts.maxOrNull()?.coerceAtLeast(1L) ?: 1L
        val factionColumnGap = 8
        val factionColumnWidth = (cardWidth - 24 - factionColumnGap * 2) / 3
        factions.forEachIndexed { factionIndex, (label, factionColor, _) ->
          val amount = amounts[factionIndex]
          val columnX = cardX + 12 + factionIndex * (factionColumnWidth + factionColumnGap)
          val amountText = amount.humanReadableAbbreviation()
          g.font = Font(Font.SANS_SERIF, Font.BOLD, 10)
          val valueWidth = g.fontMetrics.stringWidth(amountText).coerceAtLeast(26)
          val valueX = columnX + factionColumnWidth - valueWidth
          val labelText = fitText(g, label, (valueX - columnX - 4).coerceAtLeast(1), 9, bold = true)
          drawText(g, labelText, columnX, cardY + 43, 9, factionColor, bold = true)
          drawText(g, amountText, valueX, cardY + 43, 10, factionColor, bold = true)
          val barY = cardY + 52
          drawProgress(g, columnX, barY, factionColumnWidth, 8, amount.toDouble() / maxAmount, factionColor)
        }
      }
    }
    g.dispose()
    return image
  }


  private data class SpellGroup(val color: Color, val entries: List<Pair<String, Long>>)

  private data class PlayerExportCard(
    val rank: Int,
    val player: PlayerCard,
    val groups: List<SpellGroup>,
    val accent: Color,
    val height: Int,
    var x: Int = 0,
    var y: Int = 0
  )

  private fun playerCardHeight(groups: List<SpellGroup>, spellLimit: Int): Int =
    147 + groups.sumOf { 22 + it.entries.take(spellLimit).size.coerceAtLeast(1) * 18 + 8 }

  private fun drawPlayerCard(g: java.awt.Graphics2D, card: PlayerExportCard, width: Int, strings: List<String>, spellLimit: Int) {
    val player = card.player
    val x = card.x
    val y = card.y
    drawCard(g, x, y, width, card.height)

    val faction = Faction.fromString(player.lastKnownFaction)
    val factionEmblem = loadFactionEmblem(faction)
    val emblemSize = 44
    val emblemX = x + width - emblemSize - 14
    val emblemY = y + 10
    if (factionEmblem != null) {
      g.drawImage(factionEmblem, emblemX, emblemY, emblemSize, emblemSize, null)
      val factionLabel = when (faction) {
        Faction.HARANYA -> strings[8]
        Faction.NUIA -> strings[9]
        Faction.PIRATE -> strings[10]
        Faction.UNKNOWN -> ""
      }
      g.font = Font(Font.SANS_SERIF, Font.BOLD, 9)
      val labelWidth = g.fontMetrics.stringWidth(factionLabel)
      drawText(g, factionLabel, emblemX + (emblemSize - labelWidth) / 2, y + 66, 9, card.accent, bold = true)
    }
    val rankText = "${card.rank}."
    g.font = Font(Font.SANS_SERIF, Font.BOLD, 17)
    val rankWidth = g.fontMetrics.stringWidth(rankText)
    val rankX = x + 18
    drawText(g, rankText, rankX, y + 27, 17, secondary, bold = true)
    val nameX = rankX + rankWidth + 8
    val headerWidth = (emblemX - nameX - 12).coerceAtLeast(40)
    val guildText = player.lastKnownGuild.takeIf { it.isNotBlank() }?.let { "<$it>" }
    val guildMaxWidth = if (guildText == null) 0 else (headerWidth * 0.35f).toInt().coerceAtLeast(1)
    val nameWidth = (headerWidth - if (guildText == null) 0 else guildMaxWidth + 8).coerceAtLeast(40)
    val fittedName = fitText(g, player.name, nameWidth, 17, bold = true)
    drawText(g, fittedName, nameX, y + 27, 17, card.accent, bold = true)
    if (guildText != null) {
      g.font = Font(Font.SANS_SERIF, Font.BOLD, 17)
      val fittedNameWidth = g.fontMetrics.stringWidth(fittedName)
      drawText(g, fitText(g, guildText, guildMaxWidth, 10), nameX + fittedNameWidth + 8, y + 27, 10, secondary)
    }

    val spec = SpecType.fromName(player.currentBuild)
    val trees = spec?.takeUnless { it == SpecType.UNKNOWN }?.trees.orEmpty().take(3)
    val gearColor = gearScoreColor(player.lastKnownGearScore)
    val gearLabel = player.lastKnownGearScore.takeIf { it > 0 }?.toString() ?: "—"
    drawText(g, gearLabel, x + 18, y + 48, 11, Color(gearColor.toArgb(), true), bold = true)
    g.font = Font(Font.SANS_SERIF, Font.BOLD, 11)
    val gearWidth = g.fontMetrics.stringWidth(gearLabel)
    val separatorX = x + 18 + gearWidth + 6
    drawText(g, "·", separatorX, y + 48, 10, tertiary)
    g.font = Font(Font.SANS_SERIF, Font.PLAIN, 9)
    val specX = separatorX + g.fontMetrics.stringWidth("·") + 5
    drawText(g, spec?.name?.replace('_', ' ') ?: strings[6], specX, y + 48, 9, secondary)

    val treeY = y + 57
    val treeStartX = x + 18
    trees.forEachIndexed { index, tree ->
      loadSkillTreeImage(tree)?.let { icon ->
        val iconX = treeStartX + index * 36
        val iconSize = 32
        val scale = minOf(iconSize.toDouble() / icon.width, iconSize.toDouble() / icon.height)
        val drawWidth = (icon.width * scale).toInt().coerceAtLeast(1)
        val drawHeight = (icon.height * scale).toInt().coerceAtLeast(1)
        g.drawImage(icon, iconX + (iconSize - drawWidth) / 2, treeY + (iconSize - drawHeight) / 2, drawWidth, drawHeight, null)
      }
    }

    val statY = y + 98
    val statGap = 6
    val statWidth = (width - 36 - statGap * 2) / 3
    val stats = listOf(
      Triple(strings[1].uppercase(), player.sessionDamageTotal.humanReadableAbbreviation(), damage),
      Triple(strings[2].uppercase(), player.sessionHealTotal.humanReadableAbbreviation(), heals),
      Triple(strings[3].uppercase(), player.sessionCCTotal.toString(), cc)
    )
    stats.forEachIndexed { index, (label, value, color) ->
      val sx = x + 18 + index * (statWidth + statGap)
      g.color = Color(color.red, color.green, color.blue, 28)
      g.fillRoundRect(sx, statY, statWidth, 32, 7, 7)
      drawText(g, label, sx + 7, statY + 12, 8, color, bold = true)
      drawText(g, value, sx + 7, statY + 26, 11, primary, bold = true)
    }
    var groupY = y + 144
    card.groups.forEachIndexed { index, group ->
      val markerX = x + 18
      val markerY = groupY - 8
      val titleX = x + 31
      val title = strings[index + 1]
      drawLegendMarker(g, markerX, markerY, categoryColors[index])
      g.font = Font(Font.SANS_SERIF, Font.BOLD, 10)
      val titleMetrics = g.fontMetrics
      val titleBaseline = markerY + (12 + titleMetrics.ascent - titleMetrics.descent) / 2
      val titleWidth = titleMetrics.stringWidth(title)
      drawText(g, title, titleX, titleBaseline, 10, group.color, bold = true)
      g.color = Color(group.color.red, group.color.green, group.color.blue, 72)
      g.stroke = BasicStroke(1f)
      g.drawLine(titleX + titleWidth + 8, markerY + 6, x + width - 18, markerY + 6)
      val visible = group.entries.take(spellLimit)
      if (visible.isEmpty()) {
        drawText(g, strings[6], x + 18, groupY + 23, 9, tertiary)
        groupY += 30
      } else {
        val maxValue = visible.maxOf { it.second }.coerceAtLeast(1L)
        val nameWidth = (width * 0.34).toInt()
        val barX = x + 18 + nameWidth
        val valueWidth = 38
        val barWidth = (width - nameWidth - valueWidth - 54).coerceAtLeast(12)
        visible.forEachIndexed { spellIndex, (name, value) ->
          val rowY = groupY + 19 + spellIndex * 18
          drawText(g, "${spellIndex + 1}.", x + 18, rowY + 10, 9, tertiary)
          drawText(g, name.take(22), x + 36, rowY + 10, 10, primary)
          drawProgress(g, barX, rowY + 1, barWidth, 8, value.toDouble() / maxValue, group.color)
          drawText(g, value.humanReadableAbbreviation(), x + width - 18 - valueWidth, rowY + 10, 9, group.color, bold = true)
        }
        groupY += 22 + visible.size * 18
      }
      groupY += 8
    }
  }

  private fun drawLegendMarker(g: java.awt.Graphics2D, x: Int, y: Int, color: Color) {
    g.color = color
    g.fillRoundRect(x, y, 4, 12, 4, 4)
  }


  private fun sections(player: PlayerCard, limit: Int): List<SpellGroup> {
    val maxSpells = limit.coerceIn(1, 50)
    return listOf(
      SpellGroup(damage, player.sessionSpellDamageMap.entries.sortedByDescending { it.value }.take(maxSpells).map { it.key to it.value }),
      SpellGroup(heals, player.sessionSpellHealMap.entries.sortedByDescending { it.value }.take(maxSpells).map { it.key to it.value }),
      SpellGroup(cc, player.sessionSpellCCMap.entries.sortedByDescending { it.value }.take(maxSpells).map { it.key to it.value.toLong() })
    )
  }


  private fun newImage(height: Int): BufferedImage = BufferedImage(WIDTH, height.coerceAtLeast(HEADER_HEIGHT + MARGIN), BufferedImage.TYPE_INT_ARGB).also { image ->
    val g = image.createGraphics()
    g.color = background
    g.fillRect(0, 0, image.width, image.height)
    g.paint = GradientPaint(0f, 0f, Color(0xFF17191F.toInt()), WIDTH.toFloat(), image.height.toFloat(), background)
    g.fillRect(0, 0, image.width, image.height)
    g.dispose()
  }

  private fun setup(g: java.awt.Graphics2D) {
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
    g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON)
    g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
  }

  private fun drawHeader(g: java.awt.Graphics2D, title: String, subtitle: String, sessionTitle: String, sessionStart: Long) {
    val logo = loadLogo()
    if (logo != null) {
      g.drawImage(logo, MARGIN, 30, 72, 72, null)
      logo.flush()
    }
    val textX = MARGIN + 88
    val sessionDate = sessionStart.takeIf { it > 0L }?.let { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(it)) }.orEmpty()
    val headerTextWidth = WIDTH - MARGIN - textX
    drawText(g, fitText(g, title, headerTextWidth, 30, bold = true), textX, 56, 30, primary, bold = true)
    drawText(g, fitText(g, subtitle, headerTextWidth, 14), textX + 1, 82, 14, secondary)
    val metadata = listOf(sessionTitle.ifBlank { "session" }, sessionDate).filter { it.isNotBlank() }.joinToString(" · ")
    drawText(g, fitText(g, metadata, headerTextWidth, 13), textX + 1, 105, 13, tertiary)
    g.color = neutralDivider
    g.stroke = BasicStroke(2f)
    g.drawLine(textX, 121, WIDTH - MARGIN, 121)
  }

  private fun loadLogo(): BufferedImage? {
    val paths = listOf(
      "composeResources/raid_framer_desktop.composeapp.generated.resources/drawable/raidframer.ico",
      "drawable/raidframer.ico",
      "raidframer.ico"
    )
    val loader = SkillBreakdownPngRenderer::class.java.classLoader
    return paths.firstNotNullOfOrNull { path ->
      runCatching {
        loader.getResourceAsStream(path)?.use { stream ->
          val encoded = org.jetbrains.skia.Image.makeFromEncoded(stream.readBytes())
          val png = encoded.encodeToData(org.jetbrains.skia.EncodedImageFormat.PNG, 100) ?: return@use null
          javax.imageio.ImageIO.read(png.bytes.inputStream())
        }
      }.getOrNull()
    }
  }

  private fun drawCard(g: java.awt.Graphics2D, x: Int, y: Int, width: Int, height: Int) {
    g.color = cardBackground
    g.fillRoundRect(x, y, width, height, 18, 18)
    g.color = cardBorder
    g.stroke = BasicStroke(1f)
    g.drawRoundRect(x, y, width, height, 18, 18)
  }

  private fun loadSkillTreeImage(tree: SkillTreeType): BufferedImage? = skillTreeImages.computeIfAbsent(tree) {
    runCatching {
      val uri = Res.getUri(skillTreeIconAsset(tree, large = true).resourcePath)
      val svgBytes = URI(uri).toURL().openStream().use { it.readBytes() }
      renderSvgToAwtImage(svgBytes, 32)
    }.getOrNull()
  }

  private fun renderSvgToAwtImage(svgBytes: ByteArray, targetSize: Int): BufferedImage? {
    return try {
      val nativeSize = targetSize * 4
      val svgDom = SVGDOM(Data.makeFromBytes(svgBytes))
      val surface = org.jetbrains.skia.Surface.makeRasterN32Premul(nativeSize, nativeSize)
      surface.canvas.clear(0x00000000)
      surface.canvas.scale(2f, 2f)
      svgDom.setContainerSize(64f, 64f)
      svgDom.render(surface.canvas)

      val bitmap = Bitmap()
      bitmap.allocPixels(ImageInfo.makeN32Premul(nativeSize, nativeSize))
      if (!surface.readPixels(bitmap, 0, 0)) return null
      val native = BufferedImage(nativeSize, nativeSize, BufferedImage.TYPE_INT_ARGB)
      for (py in 0 until nativeSize) {
        for (px in 0 until nativeSize) {
          native.setRGB(px, py, bitmap.getColor(px, py))
        }
      }
      if (targetSize == nativeSize) native else BufferedImage(targetSize, targetSize, BufferedImage.TYPE_INT_ARGB).also { scaled ->
        val g = scaled.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        g.drawImage(native, 0, 0, targetSize, targetSize, null)
        g.dispose()
      }
    } catch (_: Exception) {
      null
    }
  }

  private fun loadFactionEmblem(faction: Faction): BufferedImage? = factionEmblems.computeIfAbsent(faction) {
    val resourceName = when (faction) {
      Faction.PIRATE -> "drawable/pirate_emblem.png"
      Faction.NUIA -> "drawable/nuian_emblem.png"
      Faction.HARANYA -> "drawable/haranyan_emblem.png"
      Faction.UNKNOWN -> return@computeIfAbsent null
    }
    runCatching {
      ImageIO.read(URI(Res.getUri(resourceName)).toURL())
    }.getOrNull()
  }

  private fun Float.toIntRgb(): Int = (this * 255).toInt().coerceIn(0, 255)

  private fun gearScoreColor(gearScore: Int): androidx.compose.ui.graphics.Color {
    val gearFraction = ((gearScore - 10_000).toFloat() / 12_000f).coerceIn(0f, 1f)
    return when {
      gearScore <= 0 -> RFColors.gearUnknown
      gearScore < 10_000 -> RFColors.gearRed
      gearFraction < 0.25f -> lerp(RFColors.gearOrange, RFColors.gearYellow, gearFraction / 0.25f)
      gearFraction < 0.5f -> lerp(RFColors.gearYellow, RFColors.gearGreen, (gearFraction - 0.25f) / 0.25f)
      gearFraction < 0.75f -> lerp(RFColors.gearGreen, RFColors.gearBlue, (gearFraction - 0.5f) / 0.25f)
      else -> lerp(RFColors.gearBlue, RFColors.gearCyan, (gearFraction - 0.75f) / 0.25f)
    }
  }

  private fun drawProgress(g: java.awt.Graphics2D, x: Int, y: Int, width: Int, height: Int, fraction: Double, color: Color) {
    val boundedWidth = width.coerceAtLeast(1)
    g.color = Color(0xFF303030.toInt())
    g.fillRoundRect(x, y, boundedWidth, height, height, height)
    g.color = color
    g.fillRoundRect(x, y, max(1, (boundedWidth * fraction.coerceIn(0.0, 1.0)).toInt()), height, height, height)
  }

  private fun drawText(g: java.awt.Graphics2D, text: String, x: Int, y: Int, size: Int, color: Color, bold: Boolean = false) {
    g.font = Font(Font.SANS_SERIF, if (bold) Font.BOLD else Font.PLAIN, size)
    g.color = color
    g.drawString(text, x, y)
  }

  private fun fitText(g: java.awt.Graphics2D, text: String, maxWidth: Int, size: Int, bold: Boolean = false): String {
    g.font = Font(Font.SANS_SERIF, if (bold) Font.BOLD else Font.PLAIN, size)
    if (g.fontMetrics.stringWidth(text) <= maxWidth) return text
    val ellipsis = "…"
    var end = text.length
    while (end > 0 && g.fontMetrics.stringWidth(text.substring(0, end) + ellipsis) > maxWidth) end--
    return text.substring(0, end) + ellipsis
  }

  private fun factionColor(faction: Faction): Color = Color(factionHighlightColor(faction).toArgb(), true)

  private fun metricColor(metric: PlayerCacheInteractor.SkillBreakdownMetric): Color = when (metric) {
    PlayerCacheInteractor.SkillBreakdownMetric.DAMAGE -> damage
    PlayerCacheInteractor.SkillBreakdownMetric.HEALS -> heals
    PlayerCacheInteractor.SkillBreakdownMetric.CC -> cc
  }

  private fun metricLabel(metric: PlayerCacheInteractor.SkillBreakdownMetric, strings: List<String>): String = when (metric) {
    PlayerCacheInteractor.SkillBreakdownMetric.DAMAGE -> strings[12]
    PlayerCacheInteractor.SkillBreakdownMetric.HEALS -> strings[13]
    PlayerCacheInteractor.SkillBreakdownMetric.CC -> strings[14]
  }
}
