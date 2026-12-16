package com.example.qeasy.di

import com.example.qeasy.auth.AuthRepository
import com.example.qeasy.auth.FirebaseAuthRepository
import com.example.qeasy.auth.FirestoreProfileRepository
import com.example.qeasy.auth.ProfileRepository
import com.example.qeasy.queue.data.FirestoreQueueRepository
import com.example.qeasy.queue.data.FirestoreTransactionRunner
import com.example.qeasy.queue.data.QueueRepository
import com.example.qeasy.queue.domain.JoinQueue
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * A tiny service locator: one place that creates the repositories, so ViewModels can simply
 * default to AppGraph.auth, AppGraph.queue, ... Tests can pass fakes instead.
 */
object AppGraph {
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    private val firebaseAuth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    val auth: AuthRepository by lazy { FirebaseAuthRepository(firebaseAuth, firestore) }
    val profiles: ProfileRepository by lazy { FirestoreProfileRepository(firestore) }
    val queue: QueueRepository by lazy { FirestoreQueueRepository(firestore) }
    val joinQueue: JoinQueue by lazy { JoinQueue(FirestoreTransactionRunner(firestore)) }
}
