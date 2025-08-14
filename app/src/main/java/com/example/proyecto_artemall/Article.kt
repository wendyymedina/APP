package com.example.proyecto_artemall.models

import org.json.JSONObject

// Clase de datos para representar un artículo de arte.
// Refleja la estructura del modelo Articulo.js en tu backend.
data class Article(
    val id: String, // El _id de MongoDB
    val nombre: String,
    val artista: String,
    val precio: Double,
    val descripcion: String,
    val imagenUrl: String?, // Puede ser nulo
    val fechaCreacion: String // O puedes usar un tipo Date si lo parseas
) {
    companion object {
        // Función de fábrica para crear un objeto Article desde un JSONObject
        fun fromJson(jsonObject: JSONObject): Article {
            return Article(
                id = jsonObject.optString("_id"),
                nombre = jsonObject.optString("nombre"),
                artista = jsonObject.optString("artista"),
                precio = jsonObject.optDouble("precio"),
                descripcion = jsonObject.optString("descripcion"),
                // --- INICIO DE CAMBIO ---
                // optString devuelve "" si la clave no existe o el valor es JSON null.
                // takeIf { it.isNotEmpty() } convierte "" a null, lo cual coincide con String?
                imagenUrl = jsonObject.optString("imagenUrl").takeIf { it.isNotEmpty() },
                // --- FIN DE CAMBIO ---
                fechaCreacion = jsonObject.optString("fechaCreacion")
            )
        }
    }

    // Función para convertir un objeto Article a un JSONObject (útil para POST/PUT)
    fun toJsonObject(): JSONObject {
        return JSONObject().apply {
            put("nombre", nombre)
            put("artista", artista)
            put("precio", precio)
            put("descripcion", descripcion)
            // Solo añadir imagenUrl si no es nulo o vacío
            if (!imagenUrl.isNullOrEmpty()) {
                put("imagenUrl", imagenUrl)
            }
            // No incluir id ni fechaCreacion al enviar al servidor (el servidor los gestiona)
        }
    }
}