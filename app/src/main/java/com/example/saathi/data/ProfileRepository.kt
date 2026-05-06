package com.example.saathi.data

import android.content.Context
import android.content.SharedPreferences

data class UserProfile(
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val gender: String = "Female",
    val travelMode: String = "Solo",
    val isGenderSpecificRoutingEnabled: Boolean = true,
    val isAutoNightModeEnabled: Boolean = true
)

class ProfileRepository(context: Context) {
    private val db = SaathiDatabase.getDatabase(context)
    private val prefs = context.getSharedPreferences("saathi_prefs", Context.MODE_PRIVATE)

    suspend fun getCurrentUser(): UserEntity? {
        val email = prefs.getString("current_user_email", null) ?: return null
        return db.userDao().getUserByEmail(email)
    }

    suspend fun updateCurrentUser(user: UserEntity) {
        db.userDao().insertUser(user)
    }

    fun setCurrentUserEmail(email: String) {
        prefs.edit().putString("current_user_email", email).apply()
    }

    suspend fun getContacts(): List<ContactEntity> {
        val email = prefs.getString("current_user_email", null) ?: return emptyList()
        return db.userDao().getContactsForUser(email)
    }

    suspend fun addContact(name: String, phone: String) {
        val email = prefs.getString("current_user_email", null) ?: return
        db.userDao().insertContact(ContactEntity(userEmail = email, name = name, phone = phone))
    }

    suspend fun deleteContact(contact: ContactEntity) {
        db.userDao().deleteContact(contact)
    }

    suspend fun getDocuments(): List<DocumentEntity> {
        val email = prefs.getString("current_user_email", null) ?: return emptyList()
        return db.userDao().getDocumentsForUser(email)
    }

    suspend fun addDocument(name: String, uri: String) {
        val email = prefs.getString("current_user_email", null) ?: return
        db.userDao().insertDocument(DocumentEntity(userEmail = email, name = name, uri = uri))
    }

    suspend fun deleteDocument(document: DocumentEntity) {
        db.userDao().deleteDocument(document)
    }
}
