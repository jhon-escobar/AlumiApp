package com.armin.alumiapp.app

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

class ProductosStartAdapter(
    private val listaProductos: List<ProductoStart>, // ✅ CAMBIADO A List (no MutableList)
    private val onVerMasClick: (ProductoStart) -> Unit,
    private val onAgregarCarritoClick: (ProductoStart) -> Unit,
    private val isUserLoggedIn: Boolean = false,
    private val tipoCliente: String = "",
    private val descuentoPorcentaje: Double = 0.0
) : RecyclerView.Adapter<ProductosStartAdapter.ProductoStartViewHolder>() {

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
            tvNombreProductoStart.text = producto.nombreProducto
            tvCodigoStart.text = producto.codigoPerfil

            val medidas = buildString {
                append("${producto.ladoA}×${producto.ladoB}")
                if (producto.ladoC.isNotEmpty()) append("×${producto.ladoC}")
                if (producto.ladoD.isNotEmpty()) append("×${producto.ladoD}")
            }
            tvMedidasStart.text = medidas

            val tieneDescuento = isUserLoggedIn && descuentoPorcentaje > 0

            if (tieneDescuento) {
                val precioOriginal = producto.precio
                val precioConDescuento = precioOriginal - (precioOriginal * descuentoPorcentaje / 100)

                tvPrecioOriginalStart.visibility = View.VISIBLE
                tvPrecioOriginalStart.text = "Bs. ${String.format("%.2f", precioOriginal)}"
                tvPrecioOriginalStart.paintFlags = tvPrecioOriginalStart.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG

                tvPrecioStart.text = String.format("%.2f", precioConDescuento)

                layoutDescuentoBadge.visibility = View.VISIBLE
                tvDescuentoBadge.text = "-${descuentoPorcentaje.toInt()}%"

                layoutDescuentoTexto.visibility = View.VISIBLE
            } else {
                tvPrecioOriginalStart.visibility = View.GONE
                tvPrecioStart.text = String.format("%.2f", producto.precio)
                layoutDescuentoBadge.visibility = View.GONE
                layoutDescuentoTexto.visibility = View.GONE
            }

            if (!producto.fotoProducto.isNullOrEmpty()) {
                cargarImagenDesdeURL(producto.fotoProducto, imgProductoStart)
            } else {
                imgProductoStart.setImageResource(R.drawable.combined_background)
                imgProductoStart.scaleType = ImageView.ScaleType.CENTER_INSIDE
            }

            btnVerMasStart.setOnClickListener {
                onVerMasClick(producto)
            }

            if (isUserLoggedIn) {
                btnAgregarCarritoStart.visibility = View.VISIBLE
                btnAgregarCarritoStart.setOnClickListener {
                    onAgregarCarritoClick(producto)
                }
            } else {
                btnAgregarCarritoStart.visibility = View.GONE
            }

            root.setOnClickListener {
                onVerMasClick(producto)
            }
        }
    }

    override fun getItemCount(): Int = listaProductos.size

    private fun cargarImagenDesdeURL(url: String, imageView: ImageView) {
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
            }
        }
    }
}

data class ProductoStart(
    val idProducto: Int,
    val nombreProducto: String,
    val codigoPerfil: String,
    val precio: Double,
    val stock: Int,
    val fotoProducto: String?,
    val categoria: String,
    val ladoA: String,
    val ladoB: String,
    val ladoC: String,
    val ladoD: String,
    val descripcion: String
)