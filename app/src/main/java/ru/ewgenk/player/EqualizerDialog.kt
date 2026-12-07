package ru.ewgenk.player

import android.content.Context
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch

object EqualizerDialog {

    fun show(context: Context) {
        val eq = EqManager.equalizer
        if (eq == null) {
            Toast.makeText(context, R.string.eq_unavailable, Toast.LENGTH_SHORT).show()
            return
        }
        val dp = context.resources.displayMetrics.density
        fun px(v: Int) = (v * dp).toInt()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(24), px(8), px(24), px(8))
        }

        val switch = MaterialSwitch(context).apply {
            text = context.getString(R.string.eq_enable)
            isChecked = EqManager.isEnabled
        }
        root.addView(switch)

        // Пресеты
        val presetNames = buildList {
            add(context.getString(R.string.eq_custom))
            for (i in 0 until eq.numberOfPresets) add(eq.getPresetName(i.toShort()))
        }
        val spinner = Spinner(context).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, presetNames)
            setSelection(EqManager.savedPreset + 1, false)
        }
        root.addView(spinner, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(8) })

        // Полосы
        val range = eq.bandLevelRange
        val min = range[0].toInt()
        val max = range[1].toInt()
        val bars = ArrayList<SeekBar>()
        val labels = ArrayList<TextView>()
        var suppress = false

        fun dbText(level: Int) = "%+.1f дБ".format(level / 100f)
        fun freqText(milliHz: Int): String {
            val hz = milliHz / 1000
            return if (hz >= 1000) "%.1f кГц".format(hz / 1000f) else "$hz Гц"
        }

        for (b in 0 until eq.numberOfBands) {
            val header = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            val freq = TextView(context).apply { text = freqText(eq.getCenterFreq(b.toShort())) }
            val value = TextView(context)
            header.addView(freq, LinearLayout.LayoutParams(0, -2, 1f))
            header.addView(value)
            root.addView(header, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(14) })

            val level = eq.getBandLevel(b.toShort()).toInt()
            value.text = dbText(level)
            val bar = SeekBar(context).apply {
                this.max = max - min
                progress = level - min
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar, p: Int, fromUser: Boolean) {
                        value.text = dbText(p + min)
                        if (fromUser) {
                            EqManager.setBand(b, p + min)
                            if (spinner.selectedItemPosition != 0) {
                                suppress = true
                                spinner.setSelection(0, false)
                            }
                        }
                    }
                    override fun onStartTrackingTouch(s: SeekBar) {}
                    override fun onStopTrackingTouch(s: SeekBar) {}
                })
            }
            root.addView(bar)
            bars += bar
            labels += value
        }

        fun refreshBars() {
            val e = EqManager.equalizer ?: return
            bars.forEachIndexed { b, bar -> bar.progress = e.getBandLevel(b.toShort()) - min }
        }

        fun setControlsEnabled(on: Boolean) {
            spinner.isEnabled = on
            bars.forEach { it.isEnabled = on }
            root.alpha = 1f
            labels.forEach { it.alpha = if (on) 1f else 0.5f }
        }
        setControlsEnabled(switch.isChecked)

        switch.setOnCheckedChangeListener { _, on ->
            EqManager.setEnabled(on)
            setControlsEnabled(on)
        }

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (suppress) { suppress = false; return }
                if (pos > 0) {
                    EqManager.usePreset(pos - 1)
                    refreshBars()
                }
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle(R.string.equalizer)
            .setView(ScrollView(context).apply { addView(root) })
            .setPositiveButton(R.string.done, null)
            .setNeutralButton(R.string.eq_reset, null)
            .show()
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
            EqManager.reset()
            refreshBars()
            if (spinner.selectedItemPosition != 0) {
                suppress = true
                spinner.setSelection(0, false)
            }
        }
    }
}
