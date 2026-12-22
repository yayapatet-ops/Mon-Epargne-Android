package fr.yayapatet.monepargne

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.widget.RemoteViews
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.min
import kotlin.random.Random

class SavingsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { manager.updateAppWidget(it, buildViews(context, it)) }
    }

    companion object {
        private const val PREFS = "mon_epargne_data"

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, SavingsWidgetProvider::class.java)
            manager.getAppWidgetIds(component).forEach { id ->
                manager.updateAppWidget(id, buildViews(context, id))
            }
        }

        private fun buildViews(context: Context, id: Int): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.savings_widget)
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val raw = prefs.getString("entries", "{}") ?: "{}"
            var balance = 0.0
            runCatching {
                val entries = JSONObject(raw)
                val keys = entries.keys()
                while (keys.hasNext()) {
                    val item = entries.getJSONObject(keys.next())
                    balance += item.optDouble("income", 0.0) - item.optDouble("expenses", 0.0)
                }
            }
            val formatted = NumberFormat.getCurrencyInstance(Locale.FRANCE).format(balance)
            views.setTextViewText(R.id.widget_amount, formatted)
            val amountColor = when {
                balance > 0.0 -> Color.rgb(92, 220, 137)
                balance < 0.0 -> Color.rgb(255, 91, 105)
                else -> Color.WHITE
            }
            views.setTextColor(R.id.widget_amount, amountColor)
            views.setImageViewBitmap(R.id.widget_background_art, createBackground())
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(
                context, id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            return views
        }

        private fun createBackground(): Bitmap {
            val width = 1000
            val height = 360
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val bounds = RectF(5f, 5f, width - 5f, height - 5f)
            val base = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(Color.rgb(28, 12, 48), Color.rgb(12, 13, 30), Color.rgb(7, 9, 20)),
                    null, Shader.TileMode.CLAMP)
            }
            canvas.drawRoundRect(bounds, 48f, 48f, base)

            val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 13f
                color = Color.rgb(180, 65, 255)
                setShadowLayer(25f, 0f, 0f, Color.rgb(190, 65, 255))
            }
            canvas.drawRoundRect(RectF(15f, 15f, width - 15f, height - 15f), 43f, 43f, glow)
            val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 5f
                color = Color.rgb(220, 145, 255)
            }
            canvas.drawRoundRect(RectF(17f, 17f, width - 17f, height - 17f), 41f, 41f, border)

            val random = Random(2027)
            repeat(145) {
                val x = random.nextFloat() * width
                val y = random.nextFloat() * height
                val radius = if (it % 13 == 0) 4.2f else if (it % 4 == 0) 2.8f else 1.7f
                val colors = intArrayOf(Color.rgb(244, 224, 255), Color.rgb(197, 154, 255), Color.rgb(255, 222, 174))
                val star = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colors[it % colors.size]
                    alpha = if (it % 5 == 0) 230 else 125
                }
                canvas.drawCircle(x, y, radius, star)
            }

            val geometry = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 4f
                color = Color.rgb(112, 38, 190)
                alpha = 95
            }
            val shapes = listOf(
                floatArrayOf(65f, 65f, 120f, 0f, 180f, 65f, 120f, 130f),
                floatArrayOf(820f, 55f, 875f, 0f, 930f, 55f, 875f, 110f),
                floatArrayOf(750f, 300f, 805f, 245f, 860f, 300f, 805f, 355f),
                floatArrayOf(145f, 300f, 200f, 245f, 255f, 300f, 200f, 355f)
            )
            shapes.forEach { p ->
                val path = Path().apply {
                    moveTo(p[0], p[1]); lineTo(p[2], p[3]); lineTo(p[4], p[5]); lineTo(p[6], p[7]); close()
                }
                canvas.drawPath(path, geometry)
            }
            return bitmap
        }
    }
}
