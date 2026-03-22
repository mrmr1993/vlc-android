/*
 * ************************************************************************
 *  TrackAdapter.kt
 * *************************************************************************
 * Copyright © 2020 VLC authors and VideoLAN
 * Author: Nicolas POMEPUY
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston MA 02110-1301, USA.
 * **************************************************************************
 *
 *
 */

package org.videolan.vlc.gui.dialogs.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import org.videolan.tools.Settings
import org.videolan.tools.dp
import org.videolan.vlc.R
import org.videolan.vlc.databinding.VideoTrackItemBinding
import org.videolan.vlc.gui.dialogs.VideoTracksDialog
import org.videolan.vlc.gui.helpers.MARQUEE_ACTION
import org.videolan.vlc.gui.helpers.enableMarqueeEffect
import org.videolan.vlc.gui.helpers.getBitmapFromDrawable
import org.videolan.vlc.util.LifecycleAwareScheduler

data class TrackOption(
        val title: String,
        @DrawableRes val icon: Int,
        val optionId: VideoTracksDialog.VideoTrackOption
)

class TrackAdapter(private val tracks: Array<VlcTrack>, var selectedTrack: VlcTrack?, val trackTypePrefix: String) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private var options: List<TrackOption> = emptyList()
    var optionClickListener: ((VideoTracksDialog.VideoTrackOption) -> Unit)? = null

    lateinit var trackSelectedListener: (VlcTrack) -> Unit
    private var scheduler: LifecycleAwareScheduler? = null

    fun setOnTrackSelectedListener(listener: (VlcTrack) -> Unit) {
        trackSelectedListener = listener
    }

    fun setOptions(options: List<TrackOption>) {
        this.options = options
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int {
        val optionCount = options.size
        return tracks.size + if (optionCount > 0) 1 + optionCount else 0
    }

    override fun getItemViewType(position: Int): Int {
        if (position < tracks.size) return VIEW_TYPE_TRACK
        if (position == tracks.size) return VIEW_TYPE_SEPARATOR
        return VIEW_TYPE_OPTION
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_SEPARATOR -> {
                val view = View(parent.context)
                view.setBackgroundColor(ContextCompat.getColor(parent.context, R.color.white_transparent_50))
                val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1.dp)
                lp.marginStart = 16.dp
                lp.marginEnd = 16.dp
                lp.topMargin = 8.dp
                lp.bottomMargin = 8.dp
                view.layoutParams = lp
                SeparatorViewHolder(view)
            }
            VIEW_TYPE_OPTION -> {
                val view = inflater.inflate(R.layout.player_overlay_track_option_item, parent, false)
                OptionViewHolder(view)
            }
            else -> {
                val binding = VideoTrackItemBinding.inflate(inflater, parent, false)
                TrackViewHolder(binding)
            }
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is TrackViewHolder -> holder.bind(tracks[position], tracks[position] == selectedTrack)
            is OptionViewHolder -> {
                val optionIndex = position - tracks.size - 1
                holder.bind(options[optionIndex])
            }
        }
    }

    override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
        super.onAttachedToRecyclerView(recyclerView)
        if (Settings.listTitleEllipsize == 4) scheduler = enableMarqueeEffect(recyclerView)
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        scheduler?.cancelAction(MARQUEE_ACTION)
        super.onViewRecycled(holder)
    }

    inner class TrackViewHolder(val binding: VideoTrackItemBinding) : RecyclerView.ViewHolder(binding.root) {

        init {
            itemView.setOnClickListener {
                if (layoutPosition < 0 || layoutPosition >= tracks.size) return@setOnClickListener
                val oldSelectedIndex = tracks.indexOf(selectedTrack)
                selectedTrack = tracks[layoutPosition]
                notifyItemChanged(oldSelectedIndex)
                notifyItemChanged(layoutPosition)
                trackSelectedListener.invoke(tracks[layoutPosition])
            }
        }

        fun bind(trackDescription: VlcTrack, selected: Boolean) {
            binding.track = trackDescription
            val context = binding.root.context
            binding.contentDescription = context.getString(R.string.talkback_track, trackTypePrefix, if (trackDescription.getId() == "-1") context.getString(R.string.disable_track) else trackDescription.getName(), if (selected) context.getString(R.string.selected) else "")
            binding.selected = selected
            binding.executePendingBindings()
        }
    }

    class SeparatorViewHolder(view: View) : RecyclerView.ViewHolder(view)

    inner class OptionViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val title: TextView = view.findViewById(R.id.option_title)
        private val icon: ImageView = view.findViewById(R.id.option_icon)

        fun bind(option: TrackOption) {
            title.text = option.title
            icon.setImageBitmap(itemView.context.getBitmapFromDrawable(option.icon))
            itemView.setOnClickListener {
                optionClickListener?.invoke(option.optionId)
            }
        }
    }

    companion object {
        const val VIEW_TYPE_TRACK = 0
        const val VIEW_TYPE_SEPARATOR = 1
        const val VIEW_TYPE_OPTION = 2
    }
}
