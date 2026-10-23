package com.alon.plantpulse.plantcare.ui.controller

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.alon.plantpulse.plantcare.ui.databinding.DialogNotificationsPickerBinding
import com.alon.plantpulse.plantcare.ui.viewmodel.NotificationSoundsPickerViewModel
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.migration.OptionalInject

@AndroidEntryPoint
@OptionalInject
class NotificationSoundsPickerDialog : DialogFragment() {

    private val viewModel: NotificationSoundsPickerViewModel by viewModels()
    private var _binding: DialogNotificationsPickerBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: NotificationSoundsAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogNotificationsPickerBinding.inflate(inflater, container, false)
        binding.lifecycleOwner = viewLifecycleOwner
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupListeners()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        adapter = NotificationSoundsAdapter { sound ->
            viewModel.selectSound(sound.uri)
        }
        binding.rvSounds.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnCancel.setOnClickListener {
            dismiss()
        }

        binding.btnOk.setOnClickListener {
            val selectedSound = viewModel.getSelectedSound()
            if (selectedSound != null) {
                // Return result via SavedStateHandle
                findNavController().previousBackStackEntry?.savedStateHandle?.set(
                    KEY_SELECTED_SOUND, selectedSound
                )
            }
            dismiss()
        }
    }

    private fun observeViewModel() {
        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            binding.uiState = state
            adapter.submitList(state.sounds)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val KEY_SELECTED_SOUND = "selected_sound"
    }
}
