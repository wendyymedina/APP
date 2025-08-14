package com.example.proyecto_artemall

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.proyecto_artemall.databinding.ActivityAdminUsersBinding
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import java.io.IOException
import androidx.appcompat.app.AlertDialog
import com.example.proyecto_artemall.models.User
import org.json.JSONArray
import org.json.JSONObject
import com.example.proyecto_artemall.R

/**
 * Actividad principal para la gestión de usuarios por un administrador.
 * Muestra una lista de usuarios y permite editar su rol y eliminarlos.
 */
class AdminUsersActivity : AppCompatActivity() {

    // Binding para acceder a las vistas del layout de manera segura
    private lateinit var binding: ActivityAdminUsersBinding
    // Cliente de OkHttp para realizar las peticiones a la API
    private val client = OkHttpClient()
    // Lista mutable de usuarios para almacenar los datos de la API
    private val userList = mutableListOf<User>()
    // Adaptador del RecyclerView para mostrar la lista de usuarios
    private lateinit var userAdapter: UserAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminUsersBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Configurar la Toolbar
        setSupportActionBar(binding.toolbar)
        // Habilitar el botón de retroceso en la barra de herramientas
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        // Configurar el RecyclerView y su adaptador
        // Los lambdas definen las acciones para los botones de editar y eliminar
        userAdapter = UserAdapter(userList, { user ->
            // El botón de editar ahora abre un diálogo completo con todos los campos
            showEditUserDialog(user)
        }, { user ->
            showDeleteConfirmationDialog(user)
        })
        binding.usersRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@AdminUsersActivity)
            adapter = userAdapter
        }

        // Llamar a la API para obtener los usuarios al iniciar la actividad
        fetchUsers()
    }

    /**
     * Realiza una petición GET a la API para obtener la lista de usuarios.
     * Muestra un spinner de carga mientras se espera la respuesta.
     */
    private fun fetchUsers() {
        binding.loadingSpinner.visibility = View.VISIBLE

        val url = "http://10.0.2.2:3000/galeria/usuario"
        val sharedPreferences = getSharedPreferences("auth_prefs", MODE_PRIVATE)
        val token = sharedPreferences.getString("jwt_token", null)

        if (token == null) {
            Toast.makeText(this, "No se encontró el token de autenticación", Toast.LENGTH_SHORT).show()
            binding.loadingSpinner.visibility = View.GONE
            return
        }

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    handleApiError("Error de red: ${e.message}")
                }
            }

            override fun onResponse(call: Call, response: Response) {
                runOnUiThread {
                    binding.loadingSpinner.visibility = View.GONE
                    if (response.isSuccessful) {
                        val responseBody = response.body?.string()
                        if (responseBody != null) {
                            try {
                                userList.clear()
                                val usersJsonArray: JSONArray?

                                // Intenta primero parsear la respuesta como un JSONArray directo
                                usersJsonArray = try {
                                    JSONArray(responseBody)
                                } catch (e: Exception) {
                                    // Si falla, intenta parsear como un JSONObject y busca el array "registros"
                                    val jsonObject = JSONObject(responseBody)
                                    jsonObject.getJSONArray("registros")
                                }

                                usersJsonArray?.let {
                                    for (i in 0 until it.length()) {
                                        val userJson = it.getJSONObject(i)
                                        userList.add(User.fromJson(userJson))
                                    }
                                }

                                userAdapter.notifyDataSetChanged()
                                Toast.makeText(this@AdminUsersActivity, "Usuarios cargados.", Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                handleApiError("Error al procesar la respuesta: ${e.message}")
                                Log.e("AdminUsersActivity", "Error de parseo JSON", e)
                            }
                        } else {
                            handleApiError("La respuesta del servidor está vacía.")
                        }
                    } else {
                        val errorMessage = response.body?.string() ?: response.message
                        handleApiError("Error de la API: ${response.code} - $errorMessage")
                    }
                }
            }
        })
    }

    /**
     * Muestra un diálogo de confirmación antes de eliminar a un usuario.
     */
    private fun showDeleteConfirmationDialog(user: User) {
        AlertDialog.Builder(this)
            .setTitle("Confirmar Eliminación")
            .setMessage("¿Estás seguro de que quieres eliminar a ${user.nombre}?")
            .setPositiveButton("Eliminar") { dialog, _ ->
                deleteUser(user)
                dialog.dismiss()
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    /**
     * Realiza una petición DELETE a la API para eliminar a un usuario.
     */
    private fun deleteUser(user: User) {
        binding.loadingSpinner.visibility = View.VISIBLE
        val url = "http://10.0.2.2:3000/galeria/usuario/_id/${user.id}"
        val sharedPreferences = getSharedPreferences("auth_prefs", MODE_PRIVATE)
        val token = sharedPreferences.getString("jwt_token", null)

        val request = Request.Builder()
            .url(url)
            .delete()
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    binding.loadingSpinner.visibility = View.GONE
                    handleApiError("Error de red al eliminar usuario: ${e.message}")
                }
            }

            override fun onResponse(call: Call, response: Response) {
                runOnUiThread {
                    binding.loadingSpinner.visibility = View.GONE
                    if (response.isSuccessful) {
                        Toast.makeText(this@AdminUsersActivity, "Usuario ${user.nombre} eliminado.", Toast.LENGTH_SHORT).show()
                        fetchUsers() // Recargar la lista después de eliminar
                    } else {
                        val errorMessage = response.body?.string() ?: response.message
                        handleApiError("Error al eliminar usuario: ${response.code} - $errorMessage")
                    }
                }
            }
        })
    }

    /**
     * Muestra un diálogo para editar todos los campos de un usuario.
     */
    private fun showEditUserDialog(user: User) {
        val view = layoutInflater.inflate(R.layout.dialog_edit_user, null)

        // Referencias a las vistas del diálogo
        val etName = view.findViewById<EditText>(R.id.et_user_name)
        val etEmail = view.findViewById<EditText>(R.id.et_user_email)
        val etPassword = view.findViewById<EditText>(R.id.et_user_password)
        val etDateOfBirth = view.findViewById<EditText>(R.id.et_user_date_of_birth)
        val spinnerGender = view.findViewById<Spinner>(R.id.spinner_user_gender)
        val spinnerRole = view.findViewById<Spinner>(R.id.spinner_user_role)

        // Llenar los campos con los datos actuales del usuario
        etName.setText(user.nombre)
        etEmail.setText(user.email)
        // No pre-llenamos la contraseña por seguridad

        // Configurar el spinner de roles
        val roles = arrayOf("usuario", "admin")
        val roleAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, roles)
        roleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerRole.adapter = roleAdapter
        val currentRoleIndex = roles.indexOf(user.role)
        if (currentRoleIndex != -1) {
            spinnerRole.setSelection(currentRoleIndex)
        }

        // Configurar el spinner de género (asumimos que tienes el valor en tu modelo)
        val genders = arrayOf("M", "F", "O")
        val genderAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, genders)
        genderAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerGender.adapter = genderAdapter
        val currentGenderIndex = genders.indexOf(user.sexo)
        if (currentGenderIndex != -1) {
            spinnerGender.setSelection(currentGenderIndex)
        }

        // Poner la fecha de nacimiento (necesitas obtenerla en la API)
        etDateOfBirth.setText(user.fechaNacimiento)


        AlertDialog.Builder(this)
            .setTitle("Editar Usuario: ${user.nombre}")
            .setView(view)
            .setPositiveButton("Guardar", null) // Se usa null para manejar el clic manualmente
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .create().apply {
                show()
                // Sobrescribimos el listener del botón positivo para evitar que el diálogo se cierre
                // si los campos están vacíos
                getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    val newName = etName.text.toString().trim()
                    val newEmail = etEmail.text.toString().trim()
                    val newPassword = etPassword.text.toString().trim()
                    val newDateOfBirth = etDateOfBirth.text.toString().trim()
                    val newGender = spinnerGender.selectedItem.toString()
                    val newRole = spinnerRole.selectedItem.toString()

                    // Validar campos
                    if (newName.isEmpty() || newEmail.isEmpty()) {
                        Toast.makeText(this@AdminUsersActivity, "El nombre y el correo no pueden estar vacíos.", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }

                    // Llamar a la función de actualización con todos los datos
                    updateUser(
                        userId = user.id,
                        nombre = newName,
                        correo = newEmail,
                        contraseña = newPassword.takeIf { it.isNotEmpty() }, // Solo si no está vacío
                        fechaNacimiento = newDateOfBirth,
                        sexo = newGender,
                        rol = newRole
                    )
                    dismiss() // Cerrar el diálogo después de enviar la petición
                }
            }
    }

    /**
     * Realiza una petición PUT a la API para actualizar un usuario con todos los campos.
     */
    private fun updateUser(
        userId: String,
        nombre: String,
        correo: String,
        contraseña: String?, // Contraseña es opcional
        fechaNacimiento: String,
        sexo: String,
        rol: String
    ) {
        binding.loadingSpinner.visibility = View.VISIBLE
        val url = "http://10.0.2.2:3000/galeria/usuario/_id/$userId"
        val sharedPreferences = getSharedPreferences("auth_prefs", MODE_PRIVATE)
        val token = sharedPreferences.getString("jwt_token", null)

        val userUpdatePayload = JSONObject().apply {
            put("nombre", nombre)
            put("correo", correo)
            put("fechaNacimiento", fechaNacimiento)
            put("sexo", sexo)
            put("rol", rol)
            // Solo añadir la contraseña si se ha proporcionado una
            if (!contraseña.isNullOrEmpty()) {
                put("contraseña", contraseña)
            }
        }
        val mediaType = "application/json".toMediaTypeOrNull()
        val requestBody = RequestBody.create(mediaType, userUpdatePayload.toString())

        val request = Request.Builder()
            .url(url)
            .put(requestBody)
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    binding.loadingSpinner.visibility = View.GONE
                    handleApiError("Error de red al actualizar usuario: ${e.message}")
                }
            }

            override fun onResponse(call: Call, response: Response) {
                runOnUiThread {
                    binding.loadingSpinner.visibility = View.GONE
                    if (response.isSuccessful) {
                        Toast.makeText(this@AdminUsersActivity, "Usuario actualizado correctamente.", Toast.LENGTH_SHORT).show()
                        fetchUsers() // Recargar la lista después de actualizar
                    } else {
                        val errorMessage = response.body?.string() ?: response.message
                        handleApiError("Error al actualizar usuario: ${response.code} - $errorMessage")
                    }
                }
            }
        })
    }

    // Función original para actualizar solo el rol (ya no es necesaria, pero la dejo por si acaso)
    /*
    private fun updateUserRole(userId: String, newRole: String) {
        // ... (código anterior)
    }
    */

    /**
     * Muestra un mensaje de error y lo registra en el log.
     */
    private fun handleApiError(message: String) {
        Log.e("AdminUsersActivity", message)
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
