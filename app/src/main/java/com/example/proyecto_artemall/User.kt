package com.example.proyecto_artemall.models

import org.json.JSONObject

/**
 * Clase de modelo de datos para representar un usuario.
 * Se utiliza para mapear la respuesta JSON de la API.
 */
data class User(
    val id: String,
    val nombre: String,
    val email: String,
    val role: String,
    val fechaNacimiento: String?, // Campo nuevo para la fecha de nacimiento
    val sexo: String?             // Campo nuevo para el sexo
) {
    companion object {
        /**
         * Método de fábrica para crear un objeto User a partir de un JSONObject.
         * Se ha actualizado para incluir los nuevos campos.
         */
        fun fromJson(json: JSONObject): User {
            return User(
                id = json.optString("_id", ""),
                nombre = json.optString("nombre", "Nombre no disponible"),
                email = json.optString("correo", "Correo no disponible"),
                role = json.optString("rol", "usuario"),
                fechaNacimiento = json.optString("fechaNacimiento", null), // Usamos optString para evitar errores si el campo no existe
                sexo = json.optString("sexo", null)
            )
        }
    }
}