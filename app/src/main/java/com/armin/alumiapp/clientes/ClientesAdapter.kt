package com.armin.alumiapp.clientes

import android.graphics.Bitmap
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

class ClientesAdapter(
    private val clientes: List<Cliente>,
    private val onEditClick: (Cliente) -> Unit,
    private val onDeleteClick: (Cliente) -> Unit,
    private val puedeEditar: Boolean = false,
    private val puedeEliminar: Boolean = false,
    private val miUsuarioId: Int = 0,
    private val esCliente: Boolean = false
) : RecyclerView.Adapter<ClientesAdapter.ClienteViewHolder>() {

    class ClienteViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgFoto: ImageView = view.findViewById(R.id.imgFotoPerfil)
        val tvNombre: TextView = view.findViewById(R.id.tvNombreCliente)
        val tvEmail: TextView = view.findViewById(R.id.tvEmailCliente)
        val tvTelefono: TextView = view.findViewById(R.id.tvTelefonoCliente)
        val tvDireccion: TextView = view.findViewById(R.id.tvDireccionCliente)
        val tvTipo: TextView = view.findViewById(R.id.tvTipoCliente)
        val btnEditar: ImageButton = view.findViewById(R.id.btnEditar)
        val btnEliminar: ImageButton = view.findViewById(R.id.btnEliminar)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ClienteViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_cliente, parent, false)
        return ClienteViewHolder(view)
    }

    override fun onBindViewHolder(holder: ClienteViewHolder, position: Int) {
        val cliente = clientes[position]

        holder.tvNombre.text = cliente.nombreCompleto
        holder.tvEmail.text = cliente.email
        holder.tvTelefono.text = cliente.telefono
        holder.tvDireccion.text = cliente.direccion

        // Mostrar tipo con emoji
        holder.tvTipo.text = when (cliente.tipoUsuario.lowercase()) {
            "cliente_minorista" -> "🛒 Minorista"
            "cliente_mayorista" -> "🏢 Mayorista"
            else -> cliente.tipoUsuario
        }

        // Cargar foto desde URL
        if (!cliente.fotoPerfil.isNullOrEmpty()) {
            cargarImagenDesdeURL(cliente.fotoPerfil, holder.imgFoto)
        } else {
            holder.imgFoto.setImageResource(R.drawable.ic_baseline_person_24)
            holder.imgFoto.scaleType = ImageView.ScaleType.CENTER_INSIDE
        }

        // Configurar botón EDITAR
        val puedeEditarEste = puedeEditar || (cliente.id == miUsuarioId)

        if (puedeEditarEste) {
            holder.btnEditar.visibility = View.VISIBLE
            holder.btnEditar.setOnClickListener { onEditClick(cliente) }
        } else {
            holder.btnEditar.visibility = View.GONE
        }

        // Configurar botón ELIMINAR
        val puedeEliminarEste = puedeEliminar && (cliente.id != miUsuarioId)

        if (puedeEliminarEste) {
            holder.btnEliminar.visibility = View.VISIBLE
            holder.btnEliminar.setOnClickListener { onDeleteClick(cliente) }
        } else {
            holder.btnEliminar.visibility = View.GONE
        }
    }

    override fun getItemCount(): Int = clientes.size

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
                android.util.Log.e("ClientesAdapter", "Error al cargar imagen: ${e.message}")
            }
        }
    }
}