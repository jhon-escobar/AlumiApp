package com.armin.alumiapp.productos

import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.armin.alumiapp.R
import com.armin.alumiapp.app.Permisos
import com.armin.alumiapp.databinding.ItemProductoBinding
import java.net.URL
import java.util.concurrent.Executors

class ProductosAdapter(
    private val listaProductos: List<Producto>,
    private val miRol: String,
    private val onVerDetallesClick: (Producto) -> Unit,
    private val onEditarClick: (Producto) -> Unit,
    private val onAprobarClick: (Producto) -> Unit,
    private val onRechazarClick: (Producto) -> Unit,
    private val onEliminarClick: (Producto) -> Unit
) : RecyclerView.Adapter<ProductosAdapter.ProductoViewHolder>() {

    inner class ProductoViewHolder(val binding: ItemProductoBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductoViewHolder {
        val binding = ItemProductoBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ProductoViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ProductoViewHolder, position: Int) {
        val producto = listaProductos[position]

        with(holder.binding) {
            // Información básica
            tvNombreProducto.text = producto.nombreProducto
            tvCodigoPerfil.text = producto.codigoPerfil
            tvCategoria.text = "📦 ${producto.categoria}"

            // Medidas
            val medidas = buildString {
                append("📏 ${producto.ladoA} × ${producto.ladoB}")
                if (producto.ladoC.isNotEmpty()) append(" × ${producto.ladoC}")
                if (producto.ladoD.isNotEmpty()) append(" × ${producto.ladoD}")
                append(" mm")
            }
            tvMedidas.text = medidas

            // Precio y Stock
            tvPrecio.text = "Bs. ${String.format("%.2f", producto.precio)}"
            tvStock.text = "${producto.stock} unid."

            // Color del stock según disponibilidad
            tvStock.setTextColor(
                when {
                    producto.stock == 0 -> ContextCompat.getColor(root.context, android.R.color.holo_red_dark)
                    producto.stock < 10 -> ContextCompat.getColor(root.context, android.R.color.holo_orange_dark)
                    else -> ContextCompat.getColor(root.context, R.color.teal_200)
                }
            )

            // Estado de aprobación
            val estadoTexto = when (producto.estadoAprobacion.lowercase()) {
                "aprobado" -> "✅ Aprobado"
                "pendiente" -> "⏳ Pendiente"
                "rechazado" -> "❌ Rechazado"
                else -> "❓ Desconocido"
            }
            tvEstado.text = estadoTexto

            // Color del estado
            val colorEstado = when (producto.estadoAprobacion.lowercase()) {
                "aprobado" -> ContextCompat.getColor(root.context, android.R.color.holo_green_dark)
                "pendiente" -> ContextCompat.getColor(root.context, android.R.color.holo_orange_dark)
                "rechazado" -> ContextCompat.getColor(root.context, android.R.color.holo_red_dark)
                else -> ContextCompat.getColor(root.context, R.color.teal_200)
            }
            tvEstado.setTextColor(colorEstado)

            // Descripción (si existe)
            if (producto.descripcion.isNotEmpty()) {
                tvDescripcion.visibility = View.VISIBLE
                tvDescripcion.text = "📄 ${producto.descripcion}"
            } else {
                tvDescripcion.visibility = View.GONE
            }

            // ======= FOTO DEL PRODUCTO (por URL) =======
            if (!producto.fotoProducto.isNullOrEmpty()) {
                cargarImagenDesdeURL(producto.fotoProducto, imgProducto)
            } else {
                imgProducto.setImageResource(R.drawable.combined_background)
                imgProducto.scaleType = ImageView.ScaleType.CENTER_INSIDE
            }

            // ======= INFORMACIÓN DEL REGISTRO =======
            if (producto.estadoAprobacion.lowercase() in listOf("pendiente", "rechazado")) {
                layoutInfoRegistro.visibility = View.VISIBLE

                val infoTexto = buildString {
                    append("👤 Registrado por: ${producto.nombreUsuarioRegistro}\n")
                    append("📅 Fecha: ${producto.fechaRegistro}")

                    if (producto.estadoAprobacion.lowercase() == "rechazado" &&
                        !producto.motivoRechazo.isNullOrEmpty()) {
                        append("\n⚠️ Motivo rechazo: ${producto.motivoRechazo}")
                    }
                }
                tvInfoRegistro.text = infoTexto
            } else {
                layoutInfoRegistro.visibility = View.GONE
            }

            // ======= CONFIGURACIÓN DE BOTONES =======

            // Botón Ver Detalles - TODOS pueden ver
            btnVerDetalles.visibility = View.VISIBLE
            btnVerDetalles.setOnClickListener {
                onVerDetallesClick(producto)
            }

            // Botón Editar - Solo Admin, Gerente y Encargado de Almacén
            btnEditar.visibility = if (Permisos.puedeEditarProductos(miRol)) {
                View.VISIBLE
            } else {
                View.GONE
            }
            btnEditar.setOnClickListener {
                onEditarClick(producto)
            }

            // Botones Aprobar/Rechazar - Solo para productos PENDIENTES y solo Admin/Gerente
            val esPendiente = producto.estadoAprobacion.lowercase() == "pendiente"
            val puedeAprobar = Permisos.puedeAprobarProductos(miRol)

            btnAprobar.visibility = if (esPendiente && puedeAprobar) {
                View.VISIBLE
            } else {
                View.GONE
            }
            btnAprobar.setOnClickListener {
                onAprobarClick(producto)
            }

            btnRechazar.visibility = if (esPendiente && puedeAprobar) {
                View.VISIBLE
            } else {
                View.GONE
            }
            btnRechazar.setOnClickListener {
                onRechazarClick(producto)
            }

            // Botón Eliminar - SOLO ADMINISTRADOR
            btnEliminar.visibility = if (Permisos.puedeEliminarProductos(miRol)) {
                View.VISIBLE
            } else {
                View.GONE
            }
            btnEliminar.setOnClickListener {
                onEliminarClick(producto)
            }
        }
    }

    override fun getItemCount(): Int = listaProductos.size

    /**
     * Cargar imagen desde URL (HTTP/HTTPS)
     */
    private fun cargarImagenDesdeURL(url: String, imageView: ImageView) {
        // Placeholder mientras carga
        imageView.setImageResource(R.drawable.combined_background)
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

                Handler(Looper.getMainLooper()).post {
                    if (bitmap != null) {
                        imageView.setImageBitmap(bitmap)
                        imageView.scaleType = ImageView.ScaleType.CENTER_CROP
                    } else {
                        imageView.setImageResource(R.drawable.combined_background)
                        imageView.scaleType = ImageView.ScaleType.CENTER_INSIDE
                    }
                }
            } catch (e: Exception) {
                Handler(Looper.getMainLooper()).post {
                    imageView.setImageResource(R.drawable.combined_background)
                    imageView.scaleType = ImageView.ScaleType.CENTER_INSIDE
                }
                android.util.Log.e("ProductosAdapter", "Error al cargar imagen: ${e.message}")
            }
        }
    }
}
