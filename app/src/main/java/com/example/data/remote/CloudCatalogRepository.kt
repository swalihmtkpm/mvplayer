package com.example.data.remote

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.abs

class CloudCatalogRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access cloud storage.")
    }

    fun observeCatalogTracks(): Flow<List<CloudTrack>> = flow {
        val path = "tracks"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "catalog")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudTrack::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserPlaylists(userId: String): Flow<List<CloudPlaylist>> = flow {
        val path = "users/$userId/playlists"
        emitAll(
            db.collection("users").document(userId).collection("playlists")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudPlaylist::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addCloudTrack(
        title: String,
        streamUrl: String,
        isVideo: Boolean
    ): Result<Unit> {
        var docPath = "tracks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.length in 1..120) { "Track name must be 1 to 120 characters." }
            val resolvedUrl = when (val res = com.example.util.MediaUrlResolver.resolve(streamUrl)) {
                is com.example.util.MediaUrlResolution.Valid -> res.resolved.directUrl
                is com.example.util.MediaUrlResolution.Invalid -> throw IllegalArgumentException(res.message)
            }

            val docRef = db.collection("tracks").document()
            docPath = docRef.path
            val payload = mapOf(
                "title" to cleanTitle,
                "mediaType" to if (isVideo) "VIDEO" else "AUDIO",
                "streamUrl" to resolvedUrl,
                "accentIndex" to (abs(cleanTitle.hashCode()) % 6).toLong(),
                "visibility" to "catalog",
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCloudTrack(
        trackId: String,
        title: String,
        streamUrl: String,
        isVideo: Boolean
    ): Result<Unit> {
        val docPath = "tracks/$trackId"
        return try {
            requireUserId()
            require(trackId.isNotBlank()) { "Track ID must not be blank." }
            val cleanTitle = title.trim()
            require(cleanTitle.length in 1..120) { "Track name must be 1 to 120 characters." }
            val resolvedUrl = when (val res = com.example.util.MediaUrlResolver.resolve(streamUrl)) {
                is com.example.util.MediaUrlResolution.Valid -> res.resolved.directUrl
                is com.example.util.MediaUrlResolution.Invalid -> throw IllegalArgumentException(res.message)
            }

            db.collection("tracks").document(trackId)
                .update(
                    mapOf(
                        "title" to cleanTitle,
                        "mediaType" to if (isVideo) "VIDEO" else "AUDIO",
                        "streamUrl" to resolvedUrl,
                        "accentIndex" to (abs(cleanTitle.hashCode()) % 6).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudTrack(trackId: String): Result<Unit> {
        val docPath = "tracks/$trackId"
        return try {
            requireUserId()
            require(trackId.isNotBlank()) { "Track ID must not be blank." }
            db.collection("tracks").document(trackId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createPlaylist(userId: String, name: String): Result<Unit> {
        var docPath = "users/$userId/playlists"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account changed; please retry." }
            val cleanName = name.trim()
            require(cleanName.length in 1..80) { "Playlist name must be 1 to 80 characters." }
            val docRef = db.collection("users").document(userId).collection("playlists").document()
            docPath = docRef.path
            val payload = mapOf(
                "name" to cleanName,
                "trackIds" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun renamePlaylist(userId: String, playlistId: String, newName: String): Result<Unit> {
        val docPath = "users/$userId/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account changed; please retry." }
            val cleanName = newName.trim()
            require(cleanName.length in 1..80) { "Playlist name must be 1 to 80 characters." }
            db.collection("users").document(userId).collection("playlists").document(playlistId)
                .update(
                    mapOf(
                        "name" to cleanName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePlaylistTracks(
        userId: String,
        playlistId: String,
        trackIds: List<String>
    ): Result<Unit> {
        val docPath = "users/$userId/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account changed; please retry." }
            val bounded = trackIds.distinct().take(200)
            db.collection("users").document(userId).collection("playlists").document(playlistId)
                .update(
                    mapOf(
                        "trackIds" to bounded,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(userId: String, playlistId: String): Result<Unit> {
        val docPath = "users/$userId/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account changed; please retry." }
            db.collection("users").document(userId).collection("playlists").document(playlistId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
