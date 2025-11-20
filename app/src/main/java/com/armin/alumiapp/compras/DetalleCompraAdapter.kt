package com.armin.alumiapp.compras

import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.armin.alumiapp.R
import java.net.URL
import java.util.concurrent.Executors

class DetalleCompraAdapter(
    private val listaProductos: List<ProductoDetalle>
) : RecyclerView.Adapter<DetalleCompraAdapter.ProductoViewHolder>() {

    inner class ProductoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgProducto: ImageView = itemView.findViewById(R.id.imgCompraProducto)
        val tvNombre: TextView = itemView.findViewById(R.id.tvNombreCompraProducto)
        val tvCodigo: TextView = itemView.findViewById(R.id.tvCodigoCompra)
        val tvCategoria: TextView = itemView.findViewById(R.id.tvCategoriaCompra)
        val tvMedidas: TextView = itemView.findViewById(R.id.tvMedidasCompra)
        val tvCantidadBadge: TextView = itemView.findViewById(R.id.tvCantidadCompra)
        val tvPrecioUnitario: TextView = itemView.findViewById(R.id.tvPrecioUnitario)
        val tvPrecioTotal: TextView = itemView.findViewById(R.id.tvPrecioTotal)
        val btnAgregarCarrito: Button = itemView.findViewById(R.id.btnAgregarCarritoCompra)
        val btnVerDetalle: Button = itemView.findViewById(R.id.btnVerDetalleCompra)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductoViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_detalle_c, parent, false)
        return ProductoViewHolder(view)
    }

    override fun onBindViewHolder(holder: ProductoViewHolder, position: Int) {
        val producto = listaProductos[position]

        with(holder) {
            // Información del producto
            tvNombre.text = producto.nombreProducto
            tvCodigo.text = "🏷️ ${producto.codigoPerfil}"
            tvCategoria.text = "📂 ${producto.categoria}"

            // Medidas
            val medidas = buildString {
                append("${producto.ladoA}×${producto.ladoB}")
                if (producto.ladoC.isNotEmpty()) append("×${producto.ladoC}")
                if (producto.ladoD.isNotEmpty()) append("×${producto.ladoD}")
                append("mm")
            }
            tvMedidas.text = "📏 $medidas"

            // Cantidad
            tvCantidadBadge.text = producto.cantidad.toString()

            // Precios
            tvPrecioUnitario.text = String.format("%.2f", producto.precioUnitario)
            tvPrecioTotal.text = String.format("%.2f", producto.subtotal)

            // Imagen
            if (!producto.fotoProducto.isNullOrEmpty()) {
                cargarImagen(producto.fotoProducto, imgProducto)
            } else {
                imgProducto.setImageResource(R.drawable.combined_background)
            }

            // Ocultar botones de acción (solo es vista de detalle)
            btnAgregarCarrito.visibility = View.GONE
            btnVerDetalle.visibility = View.GONE
        }
    }

    override fun getItemCount(): Int = listaProductos.size

    private fun cargarImagen(url: String, imageView: ImageView) {
        imageView.setImageResource(R.drawable.combined_background)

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
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("DetalleCompraAdapter", "Error: ${e.message}")
            }
        }
    }
}