package com.armin.alumiapp.reportes

import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.armin.alumiapp.app.ApiHelper
import com.armin.alumiapp.databinding.ActivityDetalleReporteBinding
import org.json.JSONObject
import java.util.concurrent.Executors

class DetalleReporteActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetalleReporteBinding
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var detalleAdapter: DetalleReporteAdapter

    private var listaProductosDetalle = mutableListOf<ProductoDetalle>()
    private var categoria: String = ""
    private var periodo: String = ""
    private var fechaInicio: String? = null
    private var fechaFin: String? = null

    companion object {
        private const val TAG = "DetalleReporteActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityDetalleReporteBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)

        // Obtener parámetros
        categoria = intent.getStringExtra("categoria") ?: ""
        periodo = intent.getStringExtra("periodo") ?: "todos"
        fechaInicio = intent.getStringExtra("fecha_inicio")
        fechaFin = intent.getStringExtra("fecha_fin")

        Log.d(TAG, "📦 Categoría: $categoria, Periodo: $periodo")

        configurarVista()
        configurarRecyclerView()
        configurarBotones()
        cargarDetalleCategoria()
    }

    private fun configurarVista() {
        binding.tvCategoria.text = "📦 $categoria"
    }

    private fun configurarRecyclerView() {
        detalleAdapter = DetalleReporteAdapter(
            listaProductos = listaProductosDetalle
        )

        // ⚠️ QUITAR EL OPERADOR SAFE-CALL (?) PORQUE CAUSA PROBLEMAS
        binding.recyclerProductosDetalle.apply {
            layoutManager = LinearLayoutManager(this@DetalleReporteActivity)
            adapter = detalleAdapter
        }

        Log.d(TAG, "✅ RecyclerView configurado")
    }

    private fun configurarBotones() {
        binding.btnVolverAtras.setOnClickListener {
            finish()
        }
    }

    private fun cargarDetalleCategoria() {
        binding.progressBar.visibility = View.VISIBLE
        binding.recyclerProductosDetalle.visibility = View.GONE
        binding.tvNoProductos.visibility = View.GONE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""

                // Construir URL con parámetros
                var url = "/api/reportes/detalle-categoria?categoria=$categoria&periodo=$periodo"
                if (periodo == "personalizado" && fechaInicio != null && fechaFin != null) {
                    url += "&fecha_inicio=$fechaInicio&fecha_fin=$fechaFin"
                }

                Log.d(TAG, "📡 Solicitando: $url")

                val response = ApiHelper.realizarPeticionGETConToken(url, token)

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE

                    if (response != null) {
                        Log.d(TAG, "✅ Respuesta recibida: ${response.take(200)}")

                        try {
                            val jsonResponse = JSONObject(response)
                            val success = jsonResponse.optBoolean("success", false)

                            if (success) {
                                procesarDetalle(jsonResponse)
                            } else {
                                val message = jsonResponse.optString("message", "Error desconocido")
                                Log.e(TAG, "❌ Error del servidor: $message")
                                Toast.makeText(this, "⚠️ $message", Toast.LENGTH_SHORT).show()
                                mostrarSinProductos()
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "❌ Error al parsear JSON: ${e.message}", e)
                            Toast.makeText(this, "❌ Error al procesar datos", Toast.LENGTH_SHORT).show()
                            mostrarSinProductos()
                        }
                    } else {
                        Log.e(TAG, "❌ Respuesta nula del servidor")
                        Toast.makeText(this, "❌ Error de conexión", Toast.LENGTH_SHORT).show()
                        mostrarSinProductos()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "❌ Excepción general: ${e.message}", e)
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    mostrarSinProductos()
                }
            }
        }
    }

    private fun procesarDetalle(jsonResponse: JSONObject) {
        try {
            val productosArray = jsonResponse.getJSONArray("productos")
            val totalCategoria = jsonResponse.optDouble("total_categoria", 0.0)

            Log.d(TAG, "📊 Procesando ${productosArray.length()} productos")

            listaProductosDetalle.clear()

            for (i in 0 until productosArray.length()) {
                val prod = productosArray.getJSONObject(i)

                val producto = ProductoDetalle(
                    idProducto = prod.optInt("id_producto", 0),
                    nombreProducto = prod.optString("nombre_producto", ""),
                    codigoPerfil = prod.optString("codigo_perfil", ""),
                    categoria = prod.optString("categoria", ""),
                    precio = prod.optDouble("precio", 0.0),
                    stock = prod.optInt("stock", 0),
                    totalVendido = prod.optInt("total_vendido", 0),
                    totalIngresos = prod.optDouble("total_ingresos", 0.0),
                    numeroVentas = prod.optInt("numero_ventas", 0),
                    precioPromedio = prod.optDouble("precio_promedio", 0.0),
                    ultimaVenta = prod.optString("ultima_venta", "")
                )

                listaProductosDetalle.add(producto)
                Log.d(TAG, "✅ Producto agregado: ${producto.nombreProducto} - Vendido: ${producto.totalVendido}")
            }

            // Actualizar total
            binding.tvTotalDetalle.text = String.format("%.2f", totalCategoria)

            // Actualizar adapter
            detalleAdapter.notifyDataSetChanged()

            if (listaProductosDetalle.isEmpty()) {
                Log.w(TAG, "⚠️ Lista de productos vacía")
                mostrarSinProductos()
            } else {
                Log.d(TAG, "✅ Mostrando ${listaProductosDetalle.size} productos")
                binding.recyclerProductosDetalle.visibility = View.VISIBLE
                binding.tvNoProductos.visibility = View.GONE
            }

        } catch (e: Exception) {
            Log.e(TAG, "❌ Error al procesar detalle: ${e.message}", e)
            Toast.makeText(this, "❌ Error al procesar detalle: ${e.message}", Toast.LENGTH_SHORT).show()
            mostrarSinProductos()
        }
    }

    private fun mostrarSinProductos() {
        binding.recyclerProductosDetalle.visibility = View.GONE
        binding.tvNoProductos.visibility = View.VISIBLE
        Log.d(TAG, "📭 Mostrando mensaje: Sin productos")
    }
}

// Data class para productos del detalle
data class ProductoDetalle(
    val idProducto: Int,
    val nombreProducto: String,
    val codigoPerfil: String,
    val categoria: String,
    val precio: Double,
    val stock: Int,
    val totalVendido: Int,
    val totalIngresos: Double,
    val numeroVentas: Int,
    val precioPromedio: Double,
    val ultimaVenta: String
)