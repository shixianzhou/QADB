package com.ludoven.adbtool

import java.awt.Color
import java.awt.Dimension
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.event.ActionEvent
import java.awt.event.ActionListener
import java.awt.geom.RoundRectangle2D
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import javax.swing.JPanel
import javax.swing.JWindow
import javax.swing.SwingUtilities
import javax.swing.Timer

/**
 * 轻量启动画面。
 *
 * Compose Desktop 的首帧需要 JVM 类加载 + Skiko/Skia 初始化，冷启动通常要 3～4 秒，
 * 这段时间窗口还没出现，用户会觉得“点了没反应”。这里用 AWT 先弹一个十几毫秒就能画出来的
 * 小窗，等主窗口组合完成后再关闭（[close]），把这段空白时间填上。
 *
 * 不依赖 Compose 运行时，因此必须在 `application { }` 之前调用 [show]。
 */
internal object StartupSplash {

    private const val CARD_WIDTH = 340
    private const val CARD_HEIGHT = 122
    private const val MAX_SAFETY_MILLIS = 20_000

    @Volatile
    private var window: JWindow? = null
    private val firstShown = CountDownLatch(1)

    fun show() {
        if (!isDesktopOs()) return
        runCatching {
            SwingUtilities.invokeLater {
                val created = runCatching { createWindow() }
                created.onFailure { System.err.println("[QADB] splash create failed: $it") }
                firstShown.countDown()
            }
            // 最多等 600ms，避免启动画面本身拖慢主窗口。
            firstShown.await(600, TimeUnit.MILLISECONDS)
        }.onFailure { System.err.println("[QADB] splash show failed: $it") }
    }

    fun close() {
        SwingUtilities.invokeLater {
            runCatching {
                window?.isVisible = false
                window?.dispose()
            }
            window = null
        }
    }

    private fun isDesktopOs(): Boolean {
        val os = System.getProperty("os.name").orEmpty().lowercase()
        return os.contains("windows") || os.contains("mac") || os.contains("linux")
    }

    private fun createWindow() {
        val panel = SplashPanel()
        val splash = JWindow()
        splash.contentPane.add(panel)
        splash.isAlwaysOnTop = true
        splash.focusableWindowState = false
        runCatching {
            splash.background = Color(0, 0, 0, 0)
        }
        splash.pack()
        splash.setLocationRelativeTo(null)
        splash.isVisible = true
        window = splash

        // 兜底：主窗口若迟迟没起来，别让启动画面一直挡着。
        Timer(MAX_SAFETY_MILLIS) { close() }.apply { isRepeats = false }.start()
        panel.startAnimating()
    }

    private class SplashPanel : JPanel(), ActionListener {

        private var progress = 0f
        private var timer: Timer? = null

        init {
            isOpaque = false
            preferredSize = Dimension(CARD_WIDTH, CARD_HEIGHT)
        }

        fun startAnimating() {
            progress = 0f
            timer = Timer(16) { actionPerformed(null) }.also { it.start() }
        }

        override fun actionPerformed(e: ActionEvent?) {
            progress += 0.012f
            if (progress > 1f) progress = 0f
            repaint()
        }

        override fun paintComponent(g: Graphics) {
            super.paintComponent(g)
            val g2 = g.create() as Graphics2D
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
                g2.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON
                )

                val card = RoundRectangle2D.Float(1f, 1f, CARD_WIDTH - 2f, CARD_HEIGHT - 2f, 14f, 14f)
                g2.color = Color(0xFF, 0xFF, 0xFF)
                g2.fill(card)
                g2.color = Color(0xDD, 0xDD, 0xDD)
                g2.draw(card)

                // 品牌方块
                val badge = RoundRectangle2D.Float(26f, 30f, 46f, 46f, 10f, 10f)
                g2.color = Color(0x00, 0x78, 0xD4)
                g2.fill(badge)
                g2.color = Color.WHITE
                g2.font = Font("Segoe UI", Font.BOLD, 26)
                drawCentered(g2, "Q", 26, 30, 46, 46)

                g2.color = Color(0x1B, 0x1B, 0x1B)
                g2.font = Font("Segoe UI", Font.BOLD, 21)
                g2.drawString("QADB", 90, 52)

                g2.color = Color(0x6B, 0x6B, 0x6B)
                g2.font = Font("Microsoft YaHei UI", Font.PLAIN, 12)
                g2.drawString("Android 调试工具 · 正在启动…", 90, 74)

                // 底部细进度条
                val trackY = CARD_HEIGHT - 12f
                val trackX = 26f
                val trackWidth = CARD_WIDTH - 52f
                g2.color = Color(0xEE, 0xEE, 0xEE)
                g2.fill(RoundRectangle2D.Float(trackX, trackY, trackWidth, 3f, 3f, 3f))
                val barWidth = 74f
                val barX = trackX + (trackWidth + barWidth) * progress - barWidth
                g2.color = Color(0x00, 0x78, 0xD4)
                g2.fill(RoundRectangle2D.Float(barX, trackY, barWidth, 3f, 3f, 3f))
            } finally {
                g2.dispose()
            }
        }

        private fun drawCentered(g2: Graphics2D, text: String, x: Int, y: Int, w: Int, h: Int) {
            val metrics = g2.fontMetrics
            val tx = x + (w - metrics.stringWidth(text)) / 2
            val ty = y + (h - metrics.height) / 2 + metrics.ascent
            g2.drawString(text, tx, ty)
        }
    }
}
