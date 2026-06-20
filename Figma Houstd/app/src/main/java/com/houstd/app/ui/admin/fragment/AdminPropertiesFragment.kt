package com.houstd.app.ui.admin.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.houstd.app.data.repository.HoustdRepository
import com.houstd.app.databinding.FragmentAdminPropertiesBinding
import com.houstd.app.ui.adapter.PropertyListAdapter
import com.houstd.app.ui.student.PropertyDetailActivity
import kotlinx.coroutines.launch

class AdminPropertiesFragment : Fragment() {
    private var _binding: FragmentAdminPropertiesBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: PropertyListAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAdminPropertiesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        adapter = PropertyListAdapter(emptyList()) { property ->
            startActivity(Intent(requireContext(), PropertyDetailActivity::class.java).apply {
                putExtra("PROPERTY_ID", property.id)
                putExtra("OPEN_AS", "admin")
            })
        }
        binding.rvProperties.layoutManager = LinearLayoutManager(requireContext())
        binding.rvProperties.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        loadProperties()
    }

    private fun loadProperties() {
        lifecycleScope.launch {
            val pendingRes = HoustdRepository.getAdminUnits("PENDING")
            val pendingProps = pendingRes.getOrElse { emptyList() }
            
            val deleteRes = HoustdRepository.loadAdminDeletionRequests()
            val deleteProps = deleteRes.getOrElse { emptyList() }
            
            val allProps = (pendingProps + deleteProps).distinctBy { it.id }
            
            adapter.updateData(allProps)
            binding.tvEmpty.visibility = if (allProps.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
