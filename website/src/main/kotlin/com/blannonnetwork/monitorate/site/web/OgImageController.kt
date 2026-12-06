package com.blannonnetwork.monitorate.site.web

import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.GradientPaint
import java.awt.RenderingHints
import java.awt.geom.Path2D
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

/** Draws the 1200x630 social sharing card in Kotlin, so there is no design file to keep in sync. */
@RestController
class OgImageController {
    private val png: ByteArray by lazy { draw() }

    @GetMapping("/og.png")
    fun og(): ResponseEntity<ByteArray> = ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(png)

    private fun draw(): ByteArray {
        val w = 1200
        val h = 630
        val img = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE)

        g.color = Color(0x1F140C)
        g.fillRect(0, 0, w, h)
        // Orange slab on the right with the rising-rate line.
        g.paint = GradientPaint(760f, 0f, Color(0xFF6D00), 1200f, 630f, Color(0xC43600))
        g.fill(RoundRectangle2D.Double(780.0, -60.0, 520.0, 760.0, 80.0, 80.0))
        g.color = Color.WHITE
        g.stroke = BasicStroke(26f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g.draw(
            Path2D.Double().apply {
                moveTo(850.0, 430.0); lineTo(950.0, 330.0); lineTo(1020.0, 400.0); lineTo(1130.0, 270.0)
            },
        )
        g.draw(Path2D.Double().apply { moveTo(1060.0, 270.0); lineTo(1130.0, 270.0); lineTo(1130.0, 340.0) })

        g.color = Color(0xFFB680)
        g.font = Font(Font.SANS_SERIF, Font.BOLD, 30)
        g.drawString("MONITORATE", 80, 130)
        g.color = Color.WHITE
        g.font = Font(Font.SANS_SERIF, Font.BOLD, 92)
        g.drawString("Know what you", 76, 270)
        g.drawString("really get.", 76, 375)
        g.color = Color(0xE9D9CC)
        g.font = Font(Font.SANS_SERIF, Font.PLAIN, 32)
        g.drawString("Offline currency converter that shows", 80, 470)
        g.drawString("the hidden cost of every transfer.", 80, 515)
        g.dispose()
        return ByteArrayOutputStream().also { ImageIO.write(img, "png", it) }.toByteArray()
    }
}
