package com.adynu.GPSLiveTrackerRN.domain.state

import com.adynu.GPSLiveTrackerRN.domain.model.ToastItem
import com.adynu.GPSLiveTrackerRN.domain.model.ToastType
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ToastQueueController @Inject constructor(
    private val stateHolder: SessionStateHolder,
) {
    private val nextId = AtomicLong(1L)

    fun pushToast(message: String, type: ToastType = ToastType.INFO) {
        val item = ToastItem(id = nextId.getAndIncrement(), message = message, type = type)
        stateHolder.update { it.copy(toastQueue = it.toastQueue + item) }
    }

    fun dismissCurrent(id: Long) {
        stateHolder.update { current ->
            if (current.toastQueue.firstOrNull()?.id == id) {
                current.copy(toastQueue = current.toastQueue.drop(1))
            } else {
                current.copy(toastQueue = current.toastQueue.filterNot { item -> item.id == id })
            }
        }
    }

    fun setTopOffsetDp(dp: Int) {
        stateHolder.update { it.copy(toastTopOffsetDp = dp) }
    }
}
