package com.armin.alumiapp.productos

import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.armin.alumiapp.R
import com.armin.alumiapp.databinding.ItemProductoDestacadoBinding
import java.net.URL
import java.util.concurrent.Executors

class ProductosDestacadosAdapter(
    private val listaProductos: List<ProductoDestacado>,
    private val productosSeleccionados: MutableSet<Int>,
    private val onSelectionChanged: (Int, Boolean) -> Unit,
    private val maxSeleccion: Int = 6
) : RecyclerView.Adapter<ProductosDestacadosAdapter.ProductoDestacadoViewHolder>() {

    inner class ProductoDestacadoViewHolder(val binding: ItemProductoDestacadoBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductoDestacadoViewHolder {
        val binding = ItemProductoDestacadoBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ProductoDestacadoViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ProductoDestacadoViewHolder, position: Int) {
        val producto = listaProductos[position]

        with(holder.binding) {
            // Información del producto
            tvNombreProductoDestacado.text = producto.nombreProducto
            tvCodigoDestacado.text = "🔢 ${producto.codigoPerfil}"
            tvPrecioDestacado.text = "💰 Bs. ${String.format("%.2f", producto.precio)}"

            // Estado del checkbox
            checkBoxDestacado.isChecked = productosSeleccionados.contains(producto.idProducto)

            // Foto del producto
            if (!producto.fotoProducto.isNullOrEmpty()) {
                cargarImagenDesdeURL(producto.fotoProducto, imgProductoDestacado)
            } else {
                imgProductoDestacado.setImageResource(R.drawable.combined_background)
                imgProductoDestacado.scaleType = ImageView.ScaleType.CENTER_INSIDE
            }

            // Click en el checkbox
            checkBoxDestacado.setOnClickListener {
                val isChecked = checkBoxDestacado.isChecked

                if (isChecked) {
                    // Verificar límite de selección
                    if (productosSeleccionados.size >= maxSeleccion) {
                        checkBoxDestacado.isChecked = false
                        android.widget.Toast.makeText(
                            root.context,
                            "⚠️ Máximo $maxSeleccion productos destacados",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                        return@setOnClickListener
                    }
                    productosSeleccionados.add(producto.idProducto)
                } else {
                    productosSeleccionados.remove(producto.idProducto)
                }

                onSelectionChanged(producto.idProducto, isChecked)
            }

            // Click en toda la tarjeta también activa/desactiva
            root.setOnClickListener {
                checkBoxDestacado.performClick()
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

// Data class para ProductoDestacado
data class ProductoDestacado(
    val idProducto: Int,
    val nombreProducto: String,
    val codigoPerfil: String,
    val precio: Double,
    val fotoProducto: String?
)