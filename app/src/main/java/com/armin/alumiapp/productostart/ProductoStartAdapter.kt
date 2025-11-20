package com.armin.alumiapp.productostart

import android.graphics.BitmapFactory
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.armin.alumiapp.R
import com.armin.alumiapp.databinding.ItemProductoStartBinding
import java.net.URL
import java.util.concurrent.Executors

class ProductoStartAdapter(
    private val listaProductos: List<ProductoStart>,
    private val usuarioLogueado: Boolean,
    private val descuentoPorcentaje: Double = 0.0, // ✅ AGREGADO
    private val onVerMasClick: (ProductoStart) -> Unit,
    private val onAgregarCarritoClick: (ProductoStart) -> Unit
) : RecyclerView.Adapter<ProductoStartAdapter.ProductoStartViewHolder>() {

    inner class ProductoStartViewHolder(val binding: ItemProductoStartBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductoStartViewHolder {
        val binding = ItemProductoStartBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ProductoStartViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ProductoStartViewHolder, position: Int) {
        val producto = listaProductos[position]

        with(holder.binding) {
            // Nombre del producto
            tvNombreProductoStart.text = producto.nombreProducto

            // Código
            tvCodigoStart.text = producto.codigoPerfil

            // Medidas
            val medidas = buildString {
                append("${producto.ladoA}×${producto.ladoB}")
                if (producto.ladoC.isNotEmpty()) append("×${producto.ladoC}")
                if (producto.ladoD.isNotEmpty()) append("×${producto.ladoD}")
                append("mm")
            }
            tvMedidasStart.text = medidas

            // ======= PRECIOS Y DESCUENTOS =======
            // ✅ CAMBIADO: Usar descuentoPorcentaje en lugar de producto.descuento
            if (usuarioLogueado && descuentoPorcentaje > 0) {
                // Mostrar badge de descuento
                layoutDescuentoBadge.visibility = View.VISIBLE
                tvDescuentoBadge.text = "-${descuentoPorcentaje.toInt()}%"

                // Mostrar precio original tachado
                tvPrecioOriginalStart.visibility = View.VISIBLE
                tvPrecioOriginalStart.text = "Bs. ${String.format("%.2f", producto.precioOriginal)}"
                tvPrecioOriginalStart.paintFlags =
                    tvPrecioOriginalStart.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG

                // Mostrar precio con descuento
                tvPrecioStart.text = String.format("%.2f", producto.precioConDescuento)

                // Mostrar texto de descuento aplicado
                layoutDescuentoTexto.visibility = View.VISIBLE
            } else {
                // Sin descuento
                layoutDescuentoBadge.visibility = View.GONE
                tvPrecioOriginalStart.visibility = View.GONE
                tvPrecioStart.text = String.format("%.2f", producto.precioOriginal)
                layoutDescuentoTexto.visibility = View.GONE
            }

            // ======= FOTO DEL PRODUCTO =======
            if (!producto.fotoProducto.isNullOrEmpty()) {
                cargarImagenDesdeURL(producto.fotoProducto, imgProductoStart)
            } else {
                imgProductoStart.setImageResource(R.drawable.combined_background)
                imgProductoStart.scaleType = ImageView.ScaleType.CENTER_INSIDE
            }

            // ======= BOTONES =======

            // Botón Ver Más
            btnVerMasStart.setOnClickListener {
                onVerMasClick(producto)
            }

            // Botón Agregar al Carrito
            btnAgregarCarritoStart.setOnClickListener {
                onAgregarCarritoClick(producto)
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
                android.util.Log.e("ProductoStartAdapter", "Error al cargar imagen: ${e.message}")
            }
        }
    }
}