package com.example.receiptwise.screens

import android.util.Patterns
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.receiptwise.data.AppDatabase
import com.example.receiptwise.network.BackupManager
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

// The sign in and backup part. It is shown inside the Insights and Settings screen.
@Composable
fun AccountSection() {

    val context = LocalContext.current
    val dao = remember { AppDatabase.getInstance(context).expenseDao() }
    val scope = rememberCoroutineScope()
    val auth = FirebaseAuth.getInstance()

    // The signed in user. It is null when nobody is signed in.
    var user by remember { mutableStateOf(auth.currentUser) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    // Signs in, or makes a new account when createNew is true
    fun signIn(createNew: Boolean) {
        // Check the form first. The same rule works for both buttons.
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() || password.length < 6) {
            message = "Please enter a valid email and a password with at least 6 characters."
            return
        }
        busy = true
        val task = if (createNew) {
            auth.createUserWithEmailAndPassword(email.trim(), password)
        } else {
            auth.signInWithEmailAndPassword(email.trim(), password)
        }
        task.addOnCompleteListener { result ->
            busy = false
            if (result.isSuccessful) {
                user = auth.currentUser
                password = "" // the password is not kept after signing in
                message = ""
            } else {
                // One general message for every problem, so it does not tell
                // a stranger whether the email or the password was wrong
                message = "Sign in failed. Please check the details and try again."
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {

        if (user == null) {
            // ----- Not signed in -----
            Text("Sign in to back up your expenses online.")
            OutlinedTextField(
                value = email,
                onValueChange = { email = it.take(60) },
                label = { Text("Email") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it.take(40) },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(), // shows dots instead of letters
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { signIn(false) }, enabled = !busy) { Text("Sign in") }
                OutlinedButton(onClick = { signIn(true) }, enabled = !busy) { Text("Create account") }
            }
        } else {
            // ----- Signed in -----
            Text("Signed in as " + user?.email)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {

                // Back up: read everything from Room and send it to Firestore
                Button(onClick = {
                    scope.launch {
                        val all = dao.getAllNow()
                        BackupManager.backup(all) { ok ->
                            message = if (ok) "Backed up " + all.size + " expenses."
                            else "Backup failed. Please check the internet and try again."
                        }
                    }
                }) { Text("Back up now") }

                // Restore: download the backup and save the new ones in Room
                OutlinedButton(onClick = {
                    BackupManager.restore { backedUp ->
                        if (backedUp == null) {
                            message = "Restore failed. Please check the internet and try again."
                        } else {
                            scope.launch {
                                val onPhone = dao.getAllNow()
                                // Only add the expenses that are not already on the phone
                                val newOnes = backedUp.filter { b ->
                                    onPhone.none { it.shopName == b.shopName && it.date == b.date && it.amount == b.amount }
                                }
                                dao.insertAll(newOnes)
                                message = "Restored " + newOnes.size + " expenses."
                            }
                        }
                    }
                }) { Text("Restore") }
            }
            TextButton(onClick = {
                auth.signOut()
                user = null
                message = ""
            }) { Text("Sign out") }
        }

        // Shows the result of the last action
        if (message.isNotEmpty()) {
            Text(message)
        }
    }
}