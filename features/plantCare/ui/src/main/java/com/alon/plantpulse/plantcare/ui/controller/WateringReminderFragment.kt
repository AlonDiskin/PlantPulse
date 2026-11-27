package com.alon.plantpulse.plantcare.ui.controller

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.VisibleForTesting
import androidx.core.app.NotificationManagerCompat
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import com.alon.plantpulse.plantcare.ui.R
import com.alon.plantpulse.plantcare.ui.controller.NotificationSoundsPickerDialog.Companion.KEY_SELECTED_SOUND
import com.alon.plantpulse.plantcare.ui.databinding.FragmentWateringReminderBinding
import com.alon.plantpulse.plantcare.ui.model.FixedRecurrenceInterval
import com.alon.plantpulse.plantcare.ui.model.NotificationUiState
import com.alon.plantpulse.plantcare.ui.model.RecurrenceType
import com.alon.plantpulse.plantcare.ui.viewmodel.NotificationSoundsPickerViewModel.Companion.KEY_INITIAL_URI
import com.alon.plantpulse.plantcare.ui.viewmodel.WateringReminderViewModel
import com.google.android.material.chip.Chip
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.migration.OptionalInject
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * A fragment that allows users to schedule and manage watering reminders for a specific plant.
 */
@OptionalInject
@AndroidEntryPoint
class WateringReminderFragment : Fragment() {

    private val viewModel: WateringReminderViewModel by viewModels()
    private var _binding: FragmentWateringReminderBinding? = null
    private val binding get() = _binding!!
    private var permissionDialog: androidx.appcompat.app.AlertDialog? = null

    @VisibleForTesting
    var isSystemPermissionDialogShowing = false
    @VisibleForTesting
    val requestPermissionLauncherCallback: (Boolean) -> Unit = { isGranted ->
        isSystemPermissionDialogShowing = false

        if (isGranted && isNotificationsEnabled()) {
            onNotificationPermissionGranted()
        } else {
            showPermissionRequiredDialog()
        }
    }
    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission(),requestPermissionLauncherCallback)
    @VisibleForTesting
    val notificationSettingsLauncherCallback: (ActivityResult) -> Unit = {
        if (isNotificationsEnabled()) {
            onNotificationPermissionGranted()
        } else {
            if (!isSystemPermissionDialogShowing) {
                showPermissionRequiredDialog()
            }
        }
    }
    private val notificationSettingsLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult(),notificationSettingsLauncherCallback)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWateringReminderBinding.inflate(inflater, container, false)
        binding.lifecycleOwner = viewLifecycleOwner
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        checkAndRequestNotificationPermission()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
        permissionDialog?.dismiss()
        permissionDialog = null
    }

    fun checkAndRequestNotificationPermission() {
        if (isNotificationsEnabled()) {
            onNotificationPermissionGranted()
            return
        }

        println("SUKA 1")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            println("SUKA 2")
            isSystemPermissionDialogShowing = true
            requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            println("SUKA 3")
            showPermissionRequiredDialog()
        }
    }

    private fun isNotificationsEnabled(): Boolean {
        return NotificationManagerCompat.from(requireContext()).areNotificationsEnabled()
    }

    private fun openAppNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().packageName)
        }

        notificationSettingsLauncher.launch(intent)
    }

    private fun showPermissionRequiredDialog() {
        if (!isAdded || (permissionDialog?.isShowing ?: false)) return

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.title_notifications_required))
            .setMessage(getString(R.string.message_feature_is_unavailable))
            .setPositiveButton(getString(R.string.dialog_notification_permission_positive)) { _, _ ->
                openAppNotificationSettings()
            }
            .setNegativeButton(getString(R.string.dialog_notification_permission_negative), { _, _ ->
                closeFragment()
            })
            .setCancelable(false)
            .show()
    }

    private fun onNotificationPermissionGranted() {
        // Proceed with the notification-dependent feature
        setView()
    }

    private fun setView() {
        // Set the view model state observers
        setViewModelObservers()

        // Set ui listeners
        setReminderMessageListener()
        setReminderDateTimeSelectionListeners()
        setReminderTypeSelectionListener()
        setWeeklyRoutineSelectionListener()
        setFixedIntervalSelectionListener()
        setSoundSelectionListener()
        setSaveReminderListener()
        setCancelReminderListener()
    }

    private fun setViewModelObservers() {
        viewModel.editUiState.observe(viewLifecycleOwner) { state ->
            // Set edit state to ui
            binding.uiState = state
        }

        viewModel.statusUiState.observe(viewLifecycleOwner) { state ->
            binding.root.isEnabled = !(state.isLoading || state.isRescheduling)
            binding.btnCancelReminder.isEnabled = state.isScheduled

            if (state.isRescheduled) {
                notifyReminderRescheduled()
                closeFragment()
            }

            // Handle error state
            state.error?.let { handleError(it) }
        }
    }

    private fun notifyReminderRescheduled() {
        Snackbar.make(
            binding.root,
            R.string.message_reminder_rescheduled,
            Snackbar.LENGTH_SHORT
        ).show()
    }

    private fun closeFragment() {
        findNavController().popBackStack()
    }

    private fun handleError(error: PlantCareError) {
        when (error) {
            is PlantCareError.EmptyReminderMessage -> {
                Snackbar.make(
                    binding.root,
                    R.string.error_message_empty_reminder_message,
                    Snackbar.LENGTH_SHORT
                ).show()
            }

            is PlantCareError.Internal -> {
                Snackbar.make(
                    binding.root,
                    R.string.error_message_internal_error,
                    Snackbar.LENGTH_SHORT
                ).show()
            }
            else -> {
                // Should not handle other errors
            }
        }
    }

    private fun setReminderMessageListener() {
        binding.etReminderMessage.doAfterTextChanged {
            viewModel.updateMessage(it.toString())
        }
    }

    private fun setReminderDateTimeSelectionListeners() {
        binding.btnSelectDate.setOnClickListener {
            showDatePicker()
        }
        binding.btnSelectTime.setOnClickListener {
            showTimePicker()
        }
    }

    private fun setReminderTypeSelectionListener() {
        binding.btnTypeNone.setOnClickListener {
            viewModel.updateRecurrenceType(RecurrenceType.NONE)
        }
        binding.btnTypeRoutine.setOnClickListener {
            viewModel.updateRecurrenceType(RecurrenceType.ROUTINE)
        }
        binding.btnTypeInterval.setOnClickListener {
            viewModel.updateRecurrenceType(RecurrenceType.INTERVAL)
        }
    }

    private fun setWeeklyRoutineSelectionListener() {
        binding.chipGroupDays.setOnCheckedStateChangeListener { group, _ ->
            val selectedDays = mutableSetOf<DayOfWeek>()

            // Iterate through chips to find checked ones
            for (i in 0 until group.childCount) {
                val chip = group.getChildAt(i) as? Chip ?: continue
                if (chip.isChecked) {
                    // java.time.DayOfWeek is 1-indexed (1 = Monday, 7 = Sunday)
                    // This assumes your ChipGroup children are ordered M, T, W, T, F, S, S
                    selectedDays.add(DayOfWeek.of(i + 1))
                }
            }

            // Update the ViewModel with the new WeeklyRoutine pattern
            viewModel.updateWeeklyRoutine(selectedDays)
        }
    }

    private fun setFixedIntervalSelectionListener() {
        val tv = (binding.actvWeekOffset as? MaterialAutoCompleteTextView)!!
        tv.setOnItemClickListener { _, _, position, _ ->
            val selectedInterval = when (position) {
                0 -> FixedRecurrenceInterval.EVERY_WEEK
                1 -> FixedRecurrenceInterval.EVERY_TWO_WEEKS
                2 -> FixedRecurrenceInterval.EVERY_THREE_WEEKS
                else -> FixedRecurrenceInterval.EVERY_WEEK
            }

            viewModel.updateFixedInterval(selectedInterval)
        }
    }

    private fun setSoundSelectionListener() {
        // Observe result from NotificationSoundsPickerDialog
        findNavController().currentBackStackEntry?.savedStateHandle
        ?.getLiveData<NotificationUiState>(KEY_SELECTED_SOUND)
            ?.observe(viewLifecycleOwner) { sound ->
                viewModel.updateSound(sound.title, sound.uri)
                // Clear result to prevent re-triggering
                findNavController().currentBackStackEntry?.savedStateHandle?.remove<NotificationUiState>(KEY_SELECTED_SOUND)
            }

        binding.btnSelectSound.setOnClickListener {
            val currentUri = viewModel.editUiState.value?.selectedSoundUri
            val bundle = bundleOf(KEY_INITIAL_URI to currentUri)
            findNavController().navigate(
                R.id.action_wateringReminderFragment_to_notificationSoundsPickerDialog,
                bundle
            )
        }
    }

    private fun setSaveReminderListener() {
        binding.btnSaveReminder.setOnClickListener {
            viewModel.scheduleReminder()
        }
    }

    private fun setCancelReminderListener() {
        binding.btnCancelReminder.setOnClickListener {
            viewModel.cancelReminder()
        }
    }

    private fun showDatePicker() {
        // Initialize the Date Picker
        val datePicker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.select_watering_date)
            .setSelection(
                viewModel.editUiState.value?.selectedDate
                    ?.atStartOfDay()?.toInstant(ZoneOffset.UTC)?.toEpochMilli()
                    ?: MaterialDatePicker.todayInUtcMilliseconds()
            )
            .build()

        // Handle the selection
        datePicker.addOnPositiveButtonClickListener { selection ->
            // MaterialDatePicker returns UTC milliseconds
            val date = Instant.ofEpochMilli(selection)
                .atZone(ZoneId.of("UTC"))
                .toLocalDate()

            // Update the ViewModel
            viewModel.updateReminderDate(date)
        }

        // Show picker
        datePicker.show(parentFragmentManager, "DATE_PICKER")
    }

    private fun showTimePicker() {
        val currentTime = viewModel.editUiState.value?.selectedTime

        // Initialize the Time Picker
        val timePicker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(currentTime?.hour ?: 9)
            .setMinute(currentTime?.minute ?: 0)
            .setTitleText(R.string.select_watering_time)
            .build()

        // Handle the selection
        timePicker.addOnPositiveButtonClickListener {
            val selectedTime = LocalTime.of(timePicker.hour, timePicker.minute)

            // Update the ViewModel
            viewModel.updateReminderTime(selectedTime)
        }

        // Show the picker
        timePicker.show(parentFragmentManager, "TIME_PICKER")
    }
}
