package ru.ewgenk.player

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.color.MaterialColors

class TrackAdapter(private val onClick: (Int) -> Unit) : RecyclerView.Adapter<TrackAdapter.VH>() {

    var tracks: List<Track> = emptyList()
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    var currentId: String? = null
        set(value) {
            if (field == value) return
            val old = field
            field = value
            indexOf(old).takeIf { it >= 0 }?.let { notifyItemChanged(it) }
            indexOf(value).takeIf { it >= 0 }?.let { notifyItemChanged(it) }
        }

    fun indexOf(id: String?): Int = if (id == null) -1 else tracks.indexOfFirst { it.id.toString() == id }

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val icon: ImageView = v.findViewById(R.id.icon)
        val title: TextView = v.findViewById(R.id.title)
        val artist: TextView = v.findViewById(R.id.artist)
        val duration: TextView = v.findViewById(R.id.duration)
        val normal: ColorStateList = title.textColors
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_track, parent, false)
        return VH(v).also { h ->
            v.setOnClickListener {
                val pos = h.bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) onClick(pos)
            }
        }
    }

    override fun onBindViewHolder(h: VH, position: Int) {
        val t = tracks[position]
        h.title.text = t.title
        h.artist.text = t.artist
        h.duration.text = formatTime(t.durationMs)
        val active = t.id.toString() == currentId
        if (active) {
            val primary = MaterialColors.getColor(h.itemView, androidx.appcompat.R.attr.colorPrimary)
            h.title.setTextColor(primary)
            h.icon.imageTintList = ColorStateList.valueOf(primary)
        } else {
            h.title.setTextColor(h.normal)
            h.icon.imageTintList = ColorStateList.valueOf(
                MaterialColors.getColor(h.itemView, com.google.android.material.R.attr.colorOnSurfaceVariant)
            )
        }
    }

    override fun getItemCount() = tracks.size
}
