package com.houstd.app.ui.owner.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.houstd.app.databinding.FragmentOwnerRequestsBinding
import com.houstd.app.ui.adapter.RequestAdapter
import com.houstd.app.ui.owner.RequestDetailActivity

import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class OwnerRequestsFragment : Fragment() {
    private var _binding: FragmentOwnerRequestsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentOwnerRequestsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        binding.rvRequests.layoutManager = LinearLayoutManager(requireContext())
        
        lifecycleScope.launch {
            val requestsRes = com.houstd.app.data.repository.HoustdRepository.loadOwnerRequests()
            requestsRes.onSuccess { requests ->
                binding.emptyState.visibility = if (requests.isEmpty()) View.VISIBLE else View.GONE
                binding.rvRequests.visibility = if (requests.isEmpty()) View.GONE else View.VISIBLE
                val adapter = RequestAdapter(requests) { request ->
                    startActivity(Intent(requireContext(), RequestDetailActivity::class.java).apply {
                        putExtra("REQUEST_ID", request.id)
                        putExtra("OPEN_AS", "owner")
                    })
                }
                binding.rvRequests.adapter = adapter
            }
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
