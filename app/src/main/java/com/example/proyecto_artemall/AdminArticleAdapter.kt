package com.example.proyecto_artemall.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.proyecto_artemall.R
import com.example.proyecto_artemall.databinding.ItemAdminArticleBinding
import com.example.proyecto_artemall.models.Article

// Interfaz para manejar eventos de clic en los botones de editar y eliminar
interface OnArticleActionListener {
    fun onEditClick(article: Article)
    fun onDeleteClick(article: Article)
}

class AdminArticleAdapter(
    private val articles: MutableList<Article>, // Lista mutable para permitir añadir/eliminar
    private val listener: OnArticleActionListener // Listener para los clics en botones
) : RecyclerView.Adapter<AdminArticleAdapter.ArticleViewHolder>() {

    // ViewHolder que contiene las vistas de un solo ítem de artículo
    class ArticleViewHolder(private val binding: ItemAdminArticleBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(article: Article, listener: OnArticleActionListener) {
            binding.tvArticleName.text = article.nombre
            binding.tvArticleArtist.text = "Artista: ${article.artista}"
            binding.tvArticlePrice.text = "Precio: $${String.format("%.2f", article.precio)}" // Formatear precio

            // Configurar listeners para los botones de editar y eliminar
            binding.btnEditArticle.setOnClickListener { listener.onEditClick(article) }
            binding.btnDeleteArticle.setOnClickListener { listener.onDeleteClick(article) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ArticleViewHolder {
        // Inflar el layout del ítem y crear un ViewHolder
        val binding = ItemAdminArticleBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ArticleViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ArticleViewHolder, position: Int) {
        // Enlazar los datos del artículo con las vistas del ViewHolder
        holder.bind(articles[position], listener)
    }

    override fun getItemCount(): Int = articles.size // Devuelve el número total de ítems

    // Métodos para actualizar la lista de artículos
    fun updateArticles(newArticles: List<Article>) {
        articles.clear()
        articles.addAll(newArticles)
        notifyDataSetChanged() // Notificar al RecyclerView que los datos han cambiado
    }

    fun removeArticle(article: Article) {
        val position = articles.indexOfFirst { it.id == article.id }
        if (position != -1) {
            articles.removeAt(position)
            notifyItemRemoved(position) // Notificar la eliminación de un ítem específico
        }
    }

    fun addArticle(article: Article) {
        articles.add(0, article) // Añadir al principio
        notifyItemInserted(0)
    }

    fun updateArticle(updatedArticle: Article) {
        val position = articles.indexOfFirst { it.id == updatedArticle.id }
        if (position != -1) {
            articles[position] = updatedArticle
    notifyItemChanged(position) // Notificar el cambio de un ítem específico
}
}
}
