package com.example.qeasy.queue.ui

import com.example.qeasy.queue.domain.JoinResult

/** Progress of one "join the queue" attempt, shared by the details screen and the QR/code screen. */
sealed interface JoinState {
    data object Idle : JoinState
    data object Joining : JoinState
    data class Joined(val result: JoinResult) : JoinState
    data class Failed(val message: String, val needsLogin: Boolean = false) : JoinState
}
