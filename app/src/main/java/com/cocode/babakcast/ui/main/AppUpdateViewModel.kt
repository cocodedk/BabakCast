package com.cocode.babakcast.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cocode.babakcast.data.repository.AppUpdateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Checks for a newer BabakCast when the Home screen first opens, and holds the version to show. */
@HiltViewModel
class AppUpdateViewModel @Inject constructor(private val updates: AppUpdateRepository) : ViewModel() {

    val newVersion: StateFlow<String?> = updates.newVersion.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch { updates.checkIfDue() }
    }

    fun dismiss(version: String) {
        viewModelScope.launch { updates.dismiss(version) }
    }
}
