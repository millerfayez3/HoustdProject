package com.houstd.app.ui.admin.fragment

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.houstd.app.databinding.FragmentAdminScansBinding
import com.houstd.app.ui.adapter.AdminScanAdapter
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.houstd.app.data.repository.HoustdRepository

class AdminScansFragment : Fragment() {
    private var _binding: FragmentAdminScansBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAdminScansBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        render()
    }

    private fun render() {
        lifecycleScope.launch {
            val properties = HoustdRepository.getAdminUnits("PENDING").getOrElse { emptyList() }
            val adapter = AdminScanAdapter(
                items = properties,
                onApprove = { property ->
                    lifecycleScope.launch {
                        val propId = property.id.toIntOrNull()
                        if (propId != null) {
                            HoustdRepository.updateAdminUnitStatus(propId, "approve").onSuccess {
                                Toast.makeText(requireContext(), "${property.name} approved", Toast.LENGTH_SHORT).show()
                                render()
                            }.onFailure { err ->
                                Toast.makeText(requireContext(), err.message ?: "Failed to approve", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                },
                onReject = { property ->
                    lifecycleScope.launch {
                        val propId = property.id.toIntOrNull()
                        if (propId != null) {
                            HoustdRepository.updateAdminUnitStatus(propId, "reject").onSuccess {
                                Toast.makeText(requireContext(), "${property.name} rejected", Toast.LENGTH_SHORT).show()
                                render()
                            }.onFailure { err ->
                                Toast.makeText(requireContext(), err.message ?: "Failed to reject", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                },
                onOpen = { property ->
                    AlertDialog.Builder(requireContext())
                        .setTitle(property.name)
                        .setMessage(
                            "Owner: ${property.ownerName}\nType: ${property.type}\nLocation: ${property.location}\nPrice: EGP ${property.price.toInt()}\nVisible: ${property.isVisible}"
                        )
                        .setPositiveButton("Approve") { _, _ ->
                            lifecycleScope.launch {
                                val propId = property.id.toIntOrNull()
                                if (propId != null) {
                                    HoustdRepository.updateAdminUnitStatus(propId, "approve").onSuccess { render() }
                                }
                            }
                        }
                        .setNegativeButton("Reject") { _, _ ->
                            lifecycleScope.launch {
                                val propId = property.id.toIntOrNull()
                                if (propId != null) {
                                    HoustdRepository.updateAdminUnitStatus(propId, "reject").onSuccess { render() }
                                }
                            }
                        }
                        .show()
                }
            )
            binding.rvScans.layoutManager = LinearLayoutManager(requireContext())
            binding.rvScans.adapter = adapter
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
