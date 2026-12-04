package com.example

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File

/**
 * Isolated crash report viewer running in ":crash" process using ONLY plain Android Views.
 * Intentionally avoids Compose, ViewModel, Room, DataStore, and Application casts so it works
 * even when the main process fails during startup.
 */
class CrashReportActivity : Activity() {

    private var reportText: String = ""
    private var launchedFromCrash: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        launchedFromCrash = intent?.getBooleanExtra(EXTRA_FROM_CRASH, false) == true
        reportText = loadReportText()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#06100F"))
            fitsSystemWindows = true
            setPadding(dp(18), dp(20), dp(18), dp(18))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val titleView = TextView(this).apply {
            text = getString(R.string.crash_report_title)
            setTextColor(Color.parseColor("#F3F4F6"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            typeface = Typeface.DEFAULT_BOLD
        }
        root.addView(titleView)

        val subtitleView = TextView(this).apply {
            text = getString(R.string.crash_report_subtitle)
            setTextColor(Color.parseColor("#9AA7A5"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, dp(4), 0, dp(14))
        }
        root.addView(subtitleView)

        val cardBackground = GradientDrawable().apply {
            setColor(Color.parseColor("#0D1D1B"))
            cornerRadius = dp(18).toFloat()
            setStroke(dp(1), Color.parseColor("#24FFFFFF"))
        }

        val scrollView = ScrollView(this).apply {
            background = cardBackground
            setPadding(dp(14), dp(14), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        val traceView = TextView(this).apply {
            text = reportText
            setTextColor(Color.parseColor("#E5ECEB"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
            setLineSpacing(dp(2).toFloat(), 1.15f)
        }
        scrollView.addView(traceView)
        root.addView(scrollView)

        val buttonRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(14), 0, 0)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val copyButton = createActionButton(
            label = getString(R.string.crash_copy),
            bgColor = Color.parseColor("#2DE2B5"),
            textColor = Color.parseColor("#05221B"),
            isFirst = true
        ) {
            copyToClipboard()
        }

        val shareButton = createActionButton(
            label = getString(R.string.crash_share),
            bgColor = Color.parseColor("#18322E"),
            textColor = Color.parseColor("#F3F4F6"),
            isFirst = false
        ) {
            shareReport()
        }

        val closeButton = createActionButton(
            label = getString(R.string.crash_close),
            bgColor = Color.parseColor("#3B1B1B"),
            textColor = Color.parseColor("#FF8A80"),
            isFirst = false
        ) {
            closeViewer()
        }

        buttonRow.addView(copyButton)
        buttonRow.addView(shareButton)
        buttonRow.addView(closeButton)
        root.addView(buttonRow)

        setContentView(root)
    }

    private fun loadReportText(): String {
        val fromDisk = runCatching {
            val file = File(filesDir, CRASH_FILE_NAME)
            if (file.exists() && file.length() > 0L) file.readText() else null
        }.getOrNull()
        val fromIntent = intent?.getStringExtra(EXTRA_REPORT_TEXT)?.takeIf { it.isNotBlank() }
        return fromDisk ?: fromIntent ?: getString(R.string.crash_report_empty)
    }

    private fun copyToClipboard() {
        runCatching {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Focus Crash Report", reportText))
            Toast.makeText(this, getString(R.string.crash_copied), Toast.LENGTH_SHORT).show()
        }
    }

    private fun shareReport() {
        runCatching {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, getString(R.string.crash_report_title))
                putExtra(Intent.EXTRA_TEXT, reportText)
            }
            startActivity(Intent.createChooser(sendIntent, getString(R.string.crash_share)))
        }
    }

    private fun closeViewer() {
        if (launchedFromCrash) {
            finishAffinity()
        } else {
            finish()
        }
    }

    private fun createActionButton(
        label: String,
        bgColor: Int,
        textColor: Int,
        isFirst: Boolean,
        onClick: () -> Unit
    ): Button {
        val drawable = GradientDrawable().apply {
            setColor(bgColor)
            cornerRadius = dp(24).toFloat()
        }
        return Button(this).apply {
            text = label
            setTextColor(textColor)
            background = drawable
            isAllCaps = false
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            minHeight = dp(48)
            layoutParams = LinearLayout.LayoutParams(
                0,
                dp(48),
                1f
            ).apply {
                if (!isFirst) marginStart = dp(10)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    companion object {
        const val EXTRA_REPORT_TEXT = "extra_report_text"
        const val EXTRA_FROM_CRASH = "extra_from_crash"
        private const val CRASH_FILE_NAME = "last_crash.txt"
    }
}
