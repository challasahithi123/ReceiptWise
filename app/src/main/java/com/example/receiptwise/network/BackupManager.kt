package com.example.receiptwise.network

import com.example.receiptwise.data.Expense
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

// This object copies the expenses to Firestore and back.
// Every user has their own folder called users/their-id/expenses, and the
// Firestore rules only allow the owner to open it.
object BackupManager {

    // Finds the folder of the signed in user. Gives null if nobody is signed in.
    private fun myFolder() =
        FirebaseAuth.getInstance().currentUser?.let { user ->
            FirebaseFirestore.getInstance().collection("users").document(user.uid).collection("expenses")
        }

    // Uploads all expenses. onDone gets true if it worked.
    fun backup(expenses: List<Expense>, onDone: (Boolean) -> Unit) {
        val folder = myFolder()
        if (folder == null) {
            onDone(false)
            return
        }

        // A batch sends all the expenses in one go
        val batch = FirebaseFirestore.getInstance().batch()
        for (e in expenses) {
            // The document name is made from the content, so backing up twice
            // replaces the same document and does not make copies
            val key = (e.shopName + e.date + e.amount + e.category + e.currency).hashCode().toString()
            // Only the needed details are uploaded (no receipt photos)
            val data = mapOf(
                "shopName" to e.shopName,
                "date" to e.date,
                "amount" to e.amount,
                "category" to e.category,
                "currency" to e.currency
            )
            batch.set(folder.document(key), data)
        }
        batch.commit()
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener { onDone(false) }
    }

    // Downloads the backup. onResult gets null if something went wrong.
    fun restore(onResult: (List<Expense>?) -> Unit) {
        val folder = myFolder()
        if (folder == null) {
            onResult(null)
            return
        }
        folder.get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.documents.map { doc ->
                    Expense(
                        shopName = doc.getString("shopName") ?: "",
                        date = doc.getString("date") ?: "",
                        amount = doc.getDouble("amount") ?: 0.0,
                        category = doc.getString("category") ?: "Other",
                        currency = doc.getString("currency") ?: "GBP"
                    )
                }
                onResult(list)
            }
            .addOnFailureListener { onResult(null) }
    }
}