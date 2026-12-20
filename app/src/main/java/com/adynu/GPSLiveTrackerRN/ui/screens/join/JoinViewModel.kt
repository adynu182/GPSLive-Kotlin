package com.adynu.GPSLiveTrackerRN.ui.screens.join

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adynu.GPSLiveTrackerRN.R
import com.adynu.GPSLiveTrackerRN.core.constants.AppConstants
import com.adynu.GPSLiveTrackerRN.core.util.ClipboardHelper
import com.adynu.GPSLiveTrackerRN.core.util.RoomCodeUtil
import com.adynu.GPSLiveTrackerRN.data.preferences.UserPreferencesRepository
import com.adynu.GPSLiveTrackerRN.domain.model.ToastType
import com.adynu.GPSLiveTrackerRN.domain.state.SessionController
import com.adynu.GPSLiveTrackerRN.domain.state.SessionStateHolder
import com.adynu.GPSLiveTrackerRN.domain.state.ToastQueueController
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class JoinTab {
    CREATE,
    JOIN,
}

data class JoinUiState(
    val activeTab: JoinTab = JoinTab.CREATE,
    val generatedCode: String = RoomCodeUtil.genRoomCode(),
    val joinCode: String = "",
    val name: String = "",
    val emoji: String = AppConstants.DEFAULT_EMOJI,
    val isLoading: Boolean = false,
) {
    val activeRoomCode: String
        get() = if (activeTab == JoinTab.CREATE) generatedCode else joinCode
}

@HiltViewModel
class JoinViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefsRepo: UserPreferencesRepository,
    private val sessionStateHolder: SessionStateHolder,
    private val sessionController: SessionController,
    private val toastController: ToastQueueController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(JoinUiState())
    val uiState: StateFlow<JoinUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = prefsRepo.getUserProfile()
            // Fix Q1: pre-fill saved emoji & name into BOTH UiState and SessionState
            _uiState.update { state ->
                state.copy(
                    name = saved.name,
                    emoji = saved.emoji,
                )
            }
            sessionStateHolder.update { state ->
                state.copy(myName = saved.name.ifBlank { null }, myEmoji = saved.emoji)
            }
        }

        viewModelScope.launch {
            sessionStateHolder.state
                .map { it.pendingDeepLinkRoom }
                .distinctUntilChanged()
                .collect { pendingCode ->
                    if (!pendingCode.isNullOrEmpty()) {
                        _uiState.update {
                            it.copy(
                                activeTab = JoinTab.JOIN,
                                joinCode = pendingCode,
                            )
                        }
                        sessionController.consumePendingDeepLinkRoom()
                    }
                }
        }
    }

    fun selectTab(tab: JoinTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun regenerateCode() {
        _uiState.update { it.copy(generatedCode = RoomCodeUtil.genRoomCode()) }
    }

    fun onJoinCodeChanged(raw: String) {
        val sanitized = RoomCodeUtil.sanitizeRoomCode(raw, maxLen = AppConstants.ROOM_CODE_LENGTH)
        _uiState.update { it.copy(joinCode = sanitized) }
    }

    fun onNameChanged(raw: String) {
        _uiState.update { it.copy(name = raw.take(AppConstants.MAX_NAME_LENGTH)) }
    }

    fun selectEmoji(emoji: String) {
        _uiState.update { it.copy(emoji = emoji) }
        sessionStateHolder.update { it.copy(myEmoji = emoji) }
    }

    fun copyGeneratedCode() {
        val code = _uiState.value.generatedCode
        ClipboardHelper.copyRoomCode(context, code)
        toastController.pushToast(context.getString(R.string.toast_room_copied), ToastType.SUCCESS)
    }

    fun onJoinOnlineClick() {
        val snapshot = _uiState.value
        if (snapshot.isLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                sessionController.joinOnlineRoom(
                    rawRoomCode = snapshot.activeRoomCode,
                    rawName = snapshot.name,
                    emoji = snapshot.emoji,
                )
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun onOfflineNavClick() {
        val emoji = _uiState.value.emoji
        sessionController.startOfflineNav(emoji = emoji)
    }
}
