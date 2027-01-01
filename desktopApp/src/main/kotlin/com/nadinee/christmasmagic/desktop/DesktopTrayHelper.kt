package com.nadinee.christmasmagic.desktop

import java.awt.*
import java.awt.image.BufferedImage
import javax.swing.SwingUtilities

class DesktopTrayHandle(
    private val trayIcon: TrayIcon,
    private val dndItem: CheckboxMenuItem,
    private val soundItem: CheckboxMenuItem
) {
    fun updateState(hidden: Boolean, soundEnabled: Boolean) {
        dndItem.state = hidden
        soundItem.state = soundEnabled
    }

    fun remove() {
        runCatching { SystemTray.getSystemTray().remove(trayIcon) }
    }
}

object DesktopTrayHelper {
    fun createTreeIconImage(size: Int = 32): BufferedImage {
        val img = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)

        val s = size / 32f
        val ink = Color(0x3A, 0x26, 0x1E)
        val greenDark = Color(0x46, 0x6B, 0x2A)
        val greenLight = Color(0x6D, 0x99, 0x43)
        val trunk = Color(0x8B, 0x5A, 0x2B)
        val gold = Color(0xF5, 0xB8, 0x41)
        val red = Color(0xC9, 0x30, 0x30)

        // Ствол
        g.color = trunk
        g.fillRoundRect((13 * s).toInt(), (24 * s).toInt(), (6 * s).toInt(), (6 * s).toInt(), 2, 2)

        // Два яруса ёлочки
        val bottomTier = Polygon(
            intArrayOf((16 * s).toInt(), (4 * s).toInt(), (28 * s).toInt()),
            intArrayOf((10 * s).toInt(), (25 * s).toInt(), (25 * s).toInt()),
            3
        )
        g.color = greenDark
        g.fillPolygon(bottomTier)
        g.color = ink
        g.stroke = BasicStroke(1.6f * s)
        g.drawPolygon(bottomTier)

        val topTier = Polygon(
            intArrayOf((16 * s).toInt(), (7 * s).toInt(), (25 * s).toInt()),
            intArrayOf((5 * s).toInt(), (18 * s).toInt(), (18 * s).toInt()),
            3
        )
        g.color = greenLight
        g.fillPolygon(topTier)
        g.color = ink
        g.drawPolygon(topTier)

        // Шарики
        g.color = red
        g.fillOval((11 * s).toInt(), (19 * s).toInt(), (4 * s).toInt(), (4 * s).toInt())
        g.fillOval((18 * s).toInt(), (20 * s).toInt(), (4 * s).toInt(), (4 * s).toInt())
        g.color = gold
        g.fillOval((14 * s).toInt(), (12 * s).toInt(), (4 * s).toInt(), (4 * s).toInt())

        // Звезда
        g.color = gold
        g.fillOval((13 * s).toInt(), (1 * s).toInt(), (6 * s).toInt(), (6 * s).toInt())
        g.color = ink
        g.stroke = BasicStroke(1f * s)
        g.drawOval((13 * s).toInt(), (1 * s).toInt(), (6 * s).toInt(), (6 * s).toInt())

        g.dispose()
        return img
    }

    fun install(
        initialHidden: Boolean,
        initialSoundEnabled: Boolean,
        onToggleDock: () -> Unit,
        onToggleHidden: (Boolean) -> Unit,
        onLaunchFireworks: () -> Unit,
        onSummonPlow: () -> Unit,
        onToggleSound: (Boolean) -> Unit,
        onExit: () -> Unit
    ): DesktopTrayHandle? {
        if (!SystemTray.isSupported()) return null
        return runCatching {
            val popup = PopupMenu()

            val dockItem = MenuItem("Показать / скрыть панель").apply {
                addActionListener { SwingUtilities.invokeLater { onToggleDock() } }
            }
            val dndItem = CheckboxMenuItem("Не мешать (спрятать всё)", initialHidden).apply {
                addItemListener { SwingUtilities.invokeLater { onToggleHidden(state) } }
            }
            val fireworksItem = MenuItem("Запустить салют!").apply {
                addActionListener { SwingUtilities.invokeLater { onLaunchFireworks() } }
            }
            val plowItem = MenuItem("Вызвать снегоуборщик").apply {
                addActionListener { SwingUtilities.invokeLater { onSummonPlow() } }
            }
            val soundItem = CheckboxMenuItem("Звуковые эффекты", initialSoundEnabled).apply {
                addItemListener { SwingUtilities.invokeLater { onToggleSound(state) } }
            }
            val exitItem = MenuItem("Выход").apply {
                addActionListener { SwingUtilities.invokeLater { onExit() } }
            }

            popup.add(dockItem)
            popup.add(dndItem)
            popup.addSeparator()
            popup.add(fireworksItem)
            popup.add(plowItem)
            popup.add(soundItem)
            popup.addSeparator()
            popup.add(exitItem)

            val icon = TrayIcon(createTreeIconImage(32), "Christmas Magic Desktop", popup).apply {
                isImageAutoSize = true
                addActionListener { SwingUtilities.invokeLater { onToggleDock() } }
            }
            SystemTray.getSystemTray().add(icon)
            DesktopTrayHandle(icon, dndItem, soundItem)
        }.getOrNull()
    }
}
