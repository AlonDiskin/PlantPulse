package com.alon.plantpulse.plantcare.ui.controller

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import com.alon.plantpulse.plantcare.ui.R
import com.alon.plantpulse.plantcare.ui.databinding.FragmentLightMeterBinding
import com.alon.plantpulse.plantcare.ui.model.LightMeterStatusUiState
import com.alon.plantpulse.plantcare.ui.model.PlantCareDiagnosticUiState
import com.alon.plantpulse.plantcare.ui.viewmodel.LightMeterViewModel
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.migration.OptionalInject

/**
 * A fragment that provides real-time light intensity monitoring for a specific plant.
 *
 * This fragment uses the device's light sensor to measure lux values and compares them
 * against the plant's requirements to provide diagnostic feedback.
 */
@OptionalInject
@AndroidEntryPoint
class LightMeterFragment : Fragment() {

    private val viewModel: LightMeterViewModel by viewModels()
    private var _binding: FragmentLightMeterBinding? = null
    private val binding get() = _binding!!
    private var errorSnackbar: Snackbar? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLightMeterBinding.inflate(inflater, container, false)
        binding.lifecycleOwner = viewLifecycleOwner
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.btnSave.isEnabled = false
        setupObservers()
        setupListeners()
    }

    private fun setupObservers() {
        // Observe static plant info (Name, Range)
        viewModel.plantDiagnostic.observe(viewLifecycleOwner) { state ->
            binding.plantDiagnostic = state
            state.error?.let { showErrorNotification(it) }
        }

        // Observe real-time light status (Lux, Status)
        viewModel.meterStatus.observe(viewLifecycleOwner) { state ->
            binding.meterStatus = state
            
            // Enable save button once we have diagnostic data
            binding.btnSave.isEnabled = state.error == null && state.status.isNotEmpty()

            // Update the gauge progress
            val lux = state.luxValue.replace(",", "").toIntOrNull() ?: 0
            binding.pbLuxMeter.progress = lux

            state.error?.let { showErrorNotification(it) }
        }

        // Observe saving operation status
        viewModel.saveDiagnosticState.observe(viewLifecycleOwner) { state ->
            if (state.isSuccess) {
                Toast.makeText(requireContext(), R.string.message_diagnostic_saved, Toast.LENGTH_SHORT).show()
            }
            state.error?.let { showErrorNotification(it) }
        }
    }

    private fun setupListeners() {
        binding.onShareClickListener = View.OnClickListener {
            val diagnostic = viewModel.plantDiagnostic.value
            val status = viewModel.meterStatus.value

            if (diagnostic == null || diagnostic.plantName.isEmpty() || status == null) {
                Toast.makeText(requireContext(), R.string.message_wait_for_data, Toast.LENGTH_SHORT).show()
            } else {
                shareDiagnostic(diagnostic, status)
            }
        }

        binding.onSaveClickListener = View.OnClickListener {
            viewModel.saveCurrentDiagnostic()
        }
    }

    private fun shareDiagnostic(diagnostic: PlantCareDiagnosticUiState, status: LightMeterStatusUiState) {
        val shareText = getString(
            R.string.share_diagnostic_text,
            diagnostic.plantName,
            status.luxValue,
            status.status,
            diagnostic.recommendedRange
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        startActivity(Intent.createChooser(intent, null))
    }

    private fun showErrorNotification(error: PlantCareError) {
        when (error) {
            is PlantCareError.Internal -> {
                errorSnackbar = Snackbar.make(binding.root,
                    R.string.error_message_internal_error,
                    Snackbar.LENGTH_INDEFINITE)
                errorSnackbar?.show()
            }
            is PlantCareError.LightSensorNotExist -> {
                errorSnackbar = Snackbar.make(binding.root,
                    R.string.error_message_light_sensor_not_exist,
                    Snackbar.LENGTH_INDEFINITE)
                errorSnackbar?.show()
            }
            else -> {
                // Should not handle other errors
            }
        }
    }

    override fun onDestroyView() {
        errorSnackbar?.dismiss()
        errorSnackbar = null
        super.onDestroyView()
        _binding = null
    }
}
