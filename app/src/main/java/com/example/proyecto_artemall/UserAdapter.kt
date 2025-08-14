package com.example.proyecto_artemall

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.proyecto_artemall.models.User

/**
 * Adaptador para el RecyclerView que muestra la lista de usuarios.
 * Proporciona listeners para los botones de editar y eliminar.
 */
class UserAdapter(
    private val userList: List<User>,
    private val onEditClick: (User) -> Unit,
    private val onDeleteClick: (User) -> Unit
) : RecyclerView.Adapter<UserAdapter.UserViewHolder>() {

    /**
     * ViewHolder para los elementos de la lista de usuarios.
     * Contiene referencias a las vistas de un solo ítem.
     */
    class UserViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val userName: TextView = itemView.findViewById(R.id.user_name)
        val userEmail: TextView = itemView.findViewById(R.id.user_email)
        val userRole: TextView = itemView.findViewById(R.id.user_role)
        val editButton: Button = itemView.findViewById(R.id.edit_button)
        val deleteButton: Button = itemView.findViewById(R.id.delete_button)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        // Infla el layout para cada ítem de la lista
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.list_item_user, parent, false)
        return UserViewHolder(view)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        val user = userList[position]
        // Asigna los datos del usuario a las vistas correspondientes
        holder.userName.text = user.nombre
        holder.userEmail.text = user.email
        holder.userRole.text = "Rol: ${user.role}"

        // Asigna los listeners a los botones de editar y eliminar
        holder.editButton.setOnClickListener {
            onEditClick(user)
        }
        holder.deleteButton.setOnClickListener {
            onDeleteClick(user)
        }
    }

    override fun getItemCount() = userList.size
}