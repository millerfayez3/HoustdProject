package com.houstd.app.ui.owner.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.houstd.app.databinding.FragmentOwnerReviewsBinding
import com.houstd.app.ui.adapter.ReviewAdapter

class OwnerReviewsFragment : Fragment() {
    private var _binding: FragmentOwnerReviewsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentOwnerReviewsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.rvReviews.layoutManager = LinearLayoutManager(requireContext())
        binding.rvReviews.adapter = ReviewAdapter(emptyList())

        viewLifecycleOwner.lifecycleScope.launch {
            com.houstd.app.data.repository.HoustdRepository.loadOwnerUnits().onSuccess { properties ->
                val allReviews = properties.flatMap { it.reviews }
                binding.rvReviews.adapter = ReviewAdapter(allReviews)
            }
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
