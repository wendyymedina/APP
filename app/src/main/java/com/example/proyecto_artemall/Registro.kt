package com.example.proyecto_artemall

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.proyecto_artemall.databinding.ActivityRegistroBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class Registro : AppCompatActivity() {
    private lateinit var binding: ActivityRegistroBinding
    private val client = OkHttpClient()
    private val API_BASE_URL = "http://10.0.2.2:3000/galeria/usuario"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegistroBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupSpinners()
        setupDateOfBirthPicker()
        setupRegistrationButton()
    }

    private fun setupToolbar() {
        val toolbarMenuButton: ImageButton = binding.registroToolbar.menuButton
        toolbarMenuButton.setImageResource(R.drawable.ic_arrow_back)
        toolbarMenuButton.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
        val toolbarLogoText: TextView = binding.registroToolbar.logoText
        toolbarLogoText.text = "Registro"
    }

    private fun setupSpinners() {
        // Configuración para el Spinner de Sexo
        val sexosDisplay = arrayOf("M", "F", "O")
        val sexoAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, sexosDisplay)
        (binding.spinnerSexo as? AutoCompleteTextView)?.setAdapter(sexoAdapter)

        // Configuración para el Spinner de Rol
        val rolesDisplay = arrayOf("Usuario", "Administrador")
        val rolAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, rolesDisplay)
        (binding.spinnerRol as? AutoCompleteTextView)?.setAdapter(rolAdapter)
        (binding.spinnerRol as? AutoCompleteTextView)?.setText("Usuario", false)
    }

    private fun setupDateOfBirthPicker() {
        binding.etFechaNacimiento.setOnClickListener {
            showDatePickerDialog()
        }
    }

    private fun showDatePickerDialog() {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePickerDialog = DatePickerDialog(this,
            { _, selectedYear, selectedMonth, selectedDayOfMonth ->
                val selectedDate = String.format(Locale.getDefault(), "%02d/%02d/%d", selectedDayOfMonth, selectedMonth + 1, selectedYear)
                binding.etFechaNacimiento.setText(selectedDate)
            }, year, month, day)
        datePickerDialog.show()
    }

    private fun setupRegistrationButton() {
        binding.btnRegistro.setOnClickListener {
            val nombre = binding.etNombreRegistro.text.toString().trim()
            val correo = binding.etCorreoRegistro.text.toString().trim()
            val password = binding.etPasswordRegistro.text.toString().trim()
            val fechaNacimientoUi = binding.etFechaNacimiento.text.toString().trim()
            val sexoDisplay = binding.spinnerSexo.text.toString().trim()
            val rolDisplay = binding.spinnerRol.text.toString().trim()

            if (!validateInput(nombre, correo, password, fechaNacimientoUi, sexoDisplay, rolDisplay)) {
                return@setOnClickListener
            }

            // Mapeo de valores de UI a los valores de la API
            // El spinner de sexo ya tiene los valores 'M', 'F', 'O', así que no necesita mapeo.
            val rolesApiMap = mapOf("Usuario" to "usuario", "Administrador" to "admin", "Artista" to "artista")
            val sexoApi = sexoDisplay
            val rolApi = rolesApiMap[rolDisplay] ?: "usuario"

            // Conversión de formato de fecha
            val fechaNacimientoApi = convertDateForApi(fechaNacimientoUi)
            if (fechaNacimientoApi == null) {
                Toast.makeText(this, "Formato de fecha de nacimiento incorrecto. Usa DD/MM/YYYY", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Creación del JSON y llamada a la API
            val jsonBody = JSONObject().apply {
                put("nombre", nombre)
                put("correo", correo)
                put("contraseña", password)
                put("sexo", sexoApi)
                put("fechaNacimiento", fechaNacimientoApi) // Corregido para coincidir con el backend
                put("rol", rolApi)
            }
            registerUser(jsonBody)
        }
    }

    private fun validateInput(nombre: String, correo: String, password: String, fechaNacimiento: String, sexo: String, rol: String): Boolean {
        if (nombre.isEmpty() || correo.isEmpty() || password.isEmpty() || fechaNacimiento.isEmpty() || sexo.isEmpty() || rol.isEmpty()) {
            Toast.makeText(this, "Por favor, completa todos los campos", Toast.LENGTH_SHORT).show()
            return false
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            Toast.makeText(this, "Por favor, introduce un correo electrónico válido", Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    private fun convertDateForApi(dateString: String): String? {
        return try {
            val fromFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val toFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val date = fromFormat.parse(dateString)
            if (date != null) toFormat.format(date) else null
        } catch (e: Exception) {
            null
        }
    }

    private fun registerUser(jsonBody: JSONObject) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val requestBody = jsonBody.toString().toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull())
                val request = Request.Builder()
                    .url(API_BASE_URL)
                    .post(requestBody)
                    .build()

                val response = client.newCall(request).execute()

                runOnUiThread {
                    if (response.isSuccessful) {
                        val responseBody = response.body?.string()
                        val jsonResponse = responseBody?.let { JSONObject(it) }
                        val message = jsonResponse?.optString("message", "Registro exitoso.")
                        Toast.makeText(this@Registro, message, Toast.LENGTH_LONG).show()

                        val intent = Intent(this@Registro, Login::class.java)
                        startActivity(intent)
                        finish()
                    } else {
                        val errorBody = response.body?.string()
                        val jsonError = errorBody?.let { JSONObject(it) }
                        val errorMessage = jsonError?.optString("message", "Error desconocido en el registro.")
                        Toast.makeText(this@Registro, "Error: $errorMessage (Código: ${response.code})", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@Registro, "Error de red: ${e.message}", Toast.LENGTH_LONG).show()
                    e.printStackTrace()
                }
            }
        }
    }
}