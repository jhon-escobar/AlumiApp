package com.armin.alumiapp.usuarios

import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.armin.alumiapp.R
import com.armin.alumiapp.app.Permisos
import java.net.URL
import java.util.concurrent.Executors

class UsuariosAdapter(
    private val usuarios: List<Usuario>,
    private val onEditClick: (Usuario) -> Unit,
    private val onDeleteClick: (Usuario) -> Unit,
    private val puedeEditar: Boolean = false,
    private val puedeEliminar: Boolean = false,
    private val miUsuarioId: Int = 0
) : RecyclerView.Adapter<UsuariosAdapter.UsuarioViewHolder>() {

    class UsuarioViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgFotoPerfil: ImageView = view.findViewById(R.id.imgFotoPerfil)
        val tvNombre: TextView = view.findViewById(R.id.tvNombreUsuario)
        val tvEmail: TextView = view.findViewById(R.id.tvEmailUsuario)
        val tvTelefono: TextView = view.findViewById(R.id.tvTelefonoUsuario)
        val tvDireccion: TextView = view.findViewById(R.id.tvDireccionUsuario)
        val tvRol: TextView = view.findViewById(R.id.tvRolUsuario)
        val btnEditar: ImageButton = view.findViewById(R.id.btnEditar)
        val btnEliminar: ImageButton = view.findViewById(R.id.btnEliminar)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UsuarioViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_usuario, parent, false)
        return UsuarioViewHolder(view)
    }

    override fun onBindViewHolder(holder: UsuarioViewHolder, position: Int) {
        val usuario = usuarios[position]

        // Cargar foto de perfil desde URL
        if (!usuario.fotoPerfil.isNullOrEmpty()) {
            cargarImagenDesdeURL(usuario.fotoPerfil, holder.imgFotoPerfil)
        } else {
            holder.imgFotoPerfil.setImageResource(R.drawable.ic_baseline_person_24)
            holder.imgFotoPerfil.scaleType = ImageView.ScaleType.CENTER_INSIDE
        }

        holder.tvNombre.text = usuario.nombreCompleto
        holder.tvEmail.text = usuario.email
        holder.tvTelefono.text = usuario.telefono
        holder.tvDireccion.text = usuario.direccion

        // Mostrar rol con emoji
        holder.tvRol.text = Permisos.obtenerNombreRol(usuario.tipoUsuario)

        // Configurar botón EDITAR
        val puedeEditarEste = puedeEditar || (usuario.id == miUsuarioId)

        if (puedeEditarEste) {
            holder.btnEditar.visibility = View.VISIBLE
            holder.btnEditar.setOnClickListener { onEditClick(usuario) }
        } else {
            holder.btnEditar.visibility = View.GONE
        }

        // Configurar botón ELIMINAR
        val puedeEliminarEste = puedeEliminar && (usuario.id != miUsuarioId)

        if (puedeEliminarEste) {
            holder.btnEliminar.visibility = View.VISIBLE
            holder.btnEliminar.setOnClickListener { onDeleteClick(usuario) }
        } else {
            holder.btnEliminar.visibility = View.GONE
        }
    }

    override fun getItemCount(): Int = usuarios.size

    /**
     * Cargar imagen desde URL (HTTP)
     */
    private fun cargarImagenDesdeURL(url: String, imageView: ImageView) {
        // Mostrar placeholder mientras carga
        imageView.setImageResource(R.drawable.ic_baseline_person_24)
        imageView.scaleType = ImageView.ScaleType.CENTER_INSIDE

        Executors.newSingleThreadExecutor().execute {
            try {
                val imageUrl = URL(url)
                val connection = imageUrl.openConnection()
                connection.connectTimeout = 5000
                connection.readTimeout = 5000
                connection.connect()

                val inputStream = connection.getInputStream()
                val bitmap = BitmapFactory.decodeStream(inputStream)
                inputStream.close()

                // Actualizar UI en el hilo principal
                Handler(Looper.getMainLooper()).post {
                    if (bitmap != null) {
                        imageView.setImageBitmap(bitmap)
                        imageView.scaleType = ImageView.ScaleType.CENTER_CROP
                    } else {
                        imageView.setImageResource(R.drawable.ic_baseline_person_24)
                        imageView.scaleType = ImageView.ScaleType.CENTER_INSIDE
                    }
                }
            } catch (e: Exception) {
                // Si falla, mostrar icono por defecto
                Handler(Looper.getMainLooper()).post {
                    imageView.setImageResource(R.drawable.ic_baseline_person_24)
                    imageView.scaleType = ImageView.ScaleType.CENTER_INSIDE
                }
                android.util.Log.e("UsuariosAdapter", "Error al cargar imagen: ${e.message}")
            }
        }
    }
}