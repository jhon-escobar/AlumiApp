package com.armin.alumiapp.inventario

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
import com.armin.alumiapp.databinding.ItemInventarioBinding
import java.net.URL
import java.util.concurrent.Executors

class InventarioAdapter(
    private val listaProductos: List<ProductoInventario>,
    private val miRol: String,
    private val onEditarClick: (ProductoInventario) -> Unit,
    private val onVerDetallesClick: (ProductoInventario) -> Unit
) : RecyclerView.Adapter<InventarioAdapter.InventarioViewHolder>() {

    inner class InventarioViewHolder(val binding: ItemInventarioBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): InventarioViewHolder {
        val binding = ItemInventarioBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return InventarioViewHolder(binding)
    }

    override fun onBindViewHolder(holder: InventarioViewHolder, position: Int) {
        val producto = listaProductos[position]

        with(holder.binding) {
            // Información básica
            tvInventarioNombreProducto.text = producto.nombreProducto
            tvInventarioCodigoPerfil.text = producto.codigoPerfil
            tvInventarioCategoria.text = "📦 ${producto.categoria}"

            // Medidas
            val medidas = buildString {
                append("📏 ${producto.ladoA} × ${producto.ladoB}")
                if (producto.ladoC.isNotEmpty()) append(" × ${producto.ladoC}")
                if (producto.ladoD.isNotEmpty()) append(" × ${producto.ladoD}")
                append(" mm")
            }
            tvInventarioMedidas.text = medidas

            // Precio
            tvInventarioPrecio.text = "Bs. ${String.format("%.2f", producto.precio)}"

            // Stock con indicador visual
            tvInventarioStock.text = producto.stock.toString()

            // Cambiar color según nivel de stock
            val colorStock = when {
                producto.stock == 0 -> ContextCompat.getColor(root.context, android.R.color.holo_red_dark)
                producto.stock <= 10 -> ContextCompat.getColor(root.context, android.R.color.holo_red_light)
                producto.stock <= 20 -> ContextCompat.getColor(root.context, android.R.color.holo_orange_dark)
                producto.stock <= 50 -> ContextCompat.getColor(root.context, R.color.teal_200)
                else -> ContextCompat.getColor(root.context, android.R.color.holo_green_dark)
            }
            tvInventarioStock.setTextColor(colorStock)

            // Imagen del producto
            if (!producto.fotoProducto.isNullOrEmpty()) {
                cargarImagenDesdeURL(producto.fotoProducto, imgInventarioProducto)
            } else {
                imgInventarioProducto.setImageResource(R.drawable.combined_background)
                imgInventarioProducto.scaleType = ImageView.ScaleType.CENTER_INSIDE
            }

            // ======== Botón Editar Stock (solo roles con permiso) ========
            btnEditarStock.visibility = if (Permisos.puedeEditarProductos(miRol)) {
                View.VISIBLE
            } else {
                View.GONE
            }

            btnEditarStock.setOnClickListener {
                onEditarClick(producto)
            }

            // ======== Click en toda la card para ver detalles ========
            root.setOnClickListener {
                onVerDetallesClick(producto)
            }

            // Fondo dinámico según stock
            val fondo = when {
                producto.stock == 0 -> android.R.color.darker_gray
                producto.stock <= 10 -> R.color.red_low_stock
                else -> R.color.purple
            }
            root.setCardBackgroundColor(ContextCompat.getColor(root.context, fondo))
        }
    }

    override fun getItemCount(): Int = listaProductos.size

    /**
     * Cargar imagen desde URL
     */
    private fun cargarImagenDesdeURL(url: String, imageView: ImageView) {
        imageView.setImageResource(R.drawable.combined_background)
        imageView.scaleType = ImageView.ScaleType.CENTER_INSIDE

        Executors.newSingleThreadExecutor().execute {
            try {
                val connection = URL(url).openConnection()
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
                    }
                }
            } catch (e: Exception) {
                Handler(Looper.getMainLooper()).post {
                    imageView.setImageResource(R.drawable.combined_background)
                    imageView.scaleType = ImageView.ScaleType.CENTER_INSIDE
                }
                android.util.Log.e("InventarioAdapter", "Error al cargar imagen: ${e.message}")
            }
        }
    }
}
