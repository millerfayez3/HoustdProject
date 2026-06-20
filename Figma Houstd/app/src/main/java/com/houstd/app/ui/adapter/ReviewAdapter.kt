package com.houstd.app.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.houstd.app.data.model.Review
import com.houstd.app.databinding.ItemReviewBinding

class ReviewAdapter(
    private val items: List<Review>
) : RecyclerView.Adapter<ReviewAdapter.VH>() {

    inner class VH(private val b: ItemReviewBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(review: Review) {
            b.tvReviewerName.text  = review.userName
            b.tvReviewComment.text = review.comment
            b.tvDate.text          = review.date
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemReviewBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])
    override fun getItemCount() = items.size
}
