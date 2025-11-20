package com.armin.alumiapp.reportes

import android.app.DatePickerDialog
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.armin.alumiapp.R
import com.armin.alumiapp.app.ApiHelper
import com.armin.alumiapp.app.Permisos
import com.armin.alumiapp.databinding.ActivityReportesBinding
import org.json.JSONObject
import java.util.*
import java.util.concurrent.Executors

class ReportesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReportesBinding
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var categoriasAdapter: ReportesAdapter
    private lateinit var topProductosAdapter: TopProductosAdapter

    private var miRol: String = ""
    private var periodoSeleccionado = "hoy"
    private var fechaInicio: String? = null
    private var fechaFin: String? = null

    private var listaCategoriasReporte = mutableListOf<CategoriaReporte>()
    private var listaTopProductos = mutableListOf<ProductoTop>()

    companion object {
        private const val TAG = "ReportesActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityReportesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)
        miRol = sharedPreferences.getString("nombre_rol", "")?.lowercase() ?: ""

        // Verificar acceso
        if (!Permisos.puedeVerVentas(miRol)) {
            Toast.makeText(this, "❌ No tienes acceso a reportes", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        configurarRecyclerViews()
        configurarFiltros()
        configurarBotones()
        cargarReportes()
    }

    private fun configurarRecyclerViews() {
        // RecyclerView para categorías
        categoriasAdapter = ReportesAdapter(
            listaCategorias = listaCategoriasReporte,
            onVerDetalleClick = { categoria -> verDetalleCategoria(categoria) }
        )

        binding.recyclerCategorias.apply {
            layoutManager = LinearLayoutManager(this@ReportesActivity)
            adapter = categoriasAdapter
        }

        // RecyclerView para top productos
        topProductosAdapter = TopProductosAdapter(
            listaProductos = listaTopProductos
        )

        binding.recyclerTopProductos.apply {
            layoutManager = LinearLayoutManager(this@ReportesActivity)
            adapter = topProductosAdapter
        }

        Log.d(TAG, "✅ RecyclerViews configurados")
    }

    private fun configurarFiltros() {
        // Botones de período
        binding.btnReporteHoy.setOnClickListener {
            cambiarPeriodo("hoy")
        }

        binding.btnReporteSemana.setOnClickListener {
            cambiarPeriodo("semana")
        }

        binding.btnReporteMes.setOnClickListener {
            cambiarPeriodo("mes")
        }

        binding.btnReporteAnio.setOnClickListener {
            cambiarPeriodo("anio")
        }

        binding.btnReportePersonalizado.setOnClickListener {
            mostrarSelectorFechas()
        }

        // Botones de fechas personalizadas
        binding.btnFechaInicio.setOnClickListener {
            mostrarDatePicker { fecha ->
                fechaInicio = fecha
                binding.btnFechaInicio.text = "📅 $fecha"
            }
        }

        binding.btnFechaFin.setOnClickListener {
            mostrarDatePicker { fecha ->
                fechaFin = fecha
                binding.btnFechaFin.text = "📅 $fecha"

                // Si ambas fechas están seleccionadas, cargar reportes
                if (fechaInicio != null && fechaFin != null) {
                    periodoSeleccionado = "personalizado"
                    cargarReportes()
                }
            }
        }
    }

    private fun configurarBotones() {
        binding.btnExportarPDF.setOnClickListener {
            Toast.makeText(this, "📄 Exportar a PDF - Próximamente", Toast.LENGTH_SHORT).show()
        }

        binding.btnExportarExcel.setOnClickListener {
            Toast.makeText(this, "📊 Exportar a Excel - Próximamente", Toast.LENGTH_SHORT).show()
        }

        binding.btnVolver.setOnClickListener {
            finish()
        }
    }

    private fun cambiarPeriodo(periodo: String) {
        periodoSeleccionado = periodo
        actualizarEstadoBotones(periodo)

        // Ocultar/mostrar selector de fechas
        if (periodo == "personalizado") {
            binding.layoutFechasPersonalizadas.visibility = View.VISIBLE
        } else {
            binding.layoutFechasPersonalizadas.visibility = View.GONE
            fechaInicio = null
            fechaFin = null
            cargarReportes()
        }
    }

    private fun mostrarSelectorFechas() {
        periodoSeleccionado = "personalizado"
        actualizarEstadoBotones("personalizado")
        binding.layoutFechasPersonalizadas.visibility = View.VISIBLE
    }

    private fun actualizarEstadoBotones(periodoActivo: String) {
        // Resetear todos
        binding.btnReporteHoy.backgroundTintList = getColorStateList(android.R.color.transparent)
        binding.btnReporteSemana.backgroundTintList = getColorStateList(android.R.color.transparent)
        binding.btnReporteMes.backgroundTintList = getColorStateList(android.R.color.transparent)
        binding.btnReporteAnio.backgroundTintList = getColorStateList(android.R.color.transparent)
        binding.btnReportePersonalizado.backgroundTintList = getColorStateList(android.R.color.transparent)

        // Activar el seleccionado
        when (periodoActivo) {
            "hoy" -> binding.btnReporteHoy.backgroundTintList = getColorStateList(R.color.purple)
            "semana" -> binding.btnReporteSemana.backgroundTintList = getColorStateList(R.color.purple)
            "mes" -> binding.btnReporteMes.backgroundTintList = getColorStateList(R.color.purple)
            "anio" -> binding.btnReporteAnio.backgroundTintList = getColorStateList(R.color.purple)
            "personalizado" -> binding.btnReportePersonalizado.backgroundTintList = getColorStateList(R.color.purple)
        }
    }

    private fun mostrarDatePicker(onFechaSeleccionada: (String) -> Unit) {
        val calendario = Calendar.getInstance()

        DatePickerDialog(
            this,
            { _, year, month, day ->
                val fecha = String.format("%04d-%02d-%02d", year, month + 1, day)
                onFechaSeleccionada(fecha)
            },
            calendario.get(Calendar.YEAR),
            calendario.get(Calendar.MONTH),
            calendario.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun cargarReportes() {
        binding.progressBar.visibility = View.VISIBLE
        binding.recyclerCategorias.visibility = View.GONE
        binding.recyclerTopProductos.visibility = View.GONE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""

                // Construir URL con parámetros
                var url = "/api/reportes/resumen?periodo=$periodoSeleccionado"
                if (periodoSeleccionado == "personalizado" && fechaInicio != null && fechaFin != null) {
                    url += "&fecha_inicio=$fechaInicio&fecha_fin=$fechaFin"
                }

                Log.d(TAG, "📡 Solicitando: $url")

                val response = ApiHelper.realizarPeticionGETConToken(url, token)

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE

                    if (response != null) {
                        Log.d(TAG, "✅ Respuesta recibida")

                        try {
                            val jsonResponse = JSONObject(response)
                            val success = jsonResponse.optBoolean("success", false)

                            if (success) {
                                procesarResumen(jsonResponse)
                                cargarTopProductos()
                            } else {
                                val message = jsonResponse.optString("message", "Error desconocido")
                                Log.e(TAG, "❌ Error del servidor: $message")
                                Toast.makeText(this, "⚠️ $message", Toast.LENGTH_SHORT).show()
                                mostrarSinDatos()
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "❌ Error al parsear JSON: ${e.message}", e)
                            Toast.makeText(this, "❌ Error al procesar datos", Toast.LENGTH_SHORT).show()
                            mostrarSinDatos()
                        }
                    } else {
                        Log.e(TAG, "❌ Respuesta nula del servidor")
                        Toast.makeText(this, "❌ Error de conexión", Toast.LENGTH_SHORT).show()
                        mostrarSinDatos()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "❌ Excepción general: ${e.message}", e)
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    mostrarSinDatos()
                }
            }
        }
    }

    private fun procesarResumen(jsonResponse: JSONObject) {
        try {
            // Resumen general
            val resumen = jsonResponse.getJSONObject("resumen")
            val totalVentas = resumen.optDouble("total_ingresos", 0.0)
            val cantidadVentas = resumen.optInt("total_ventas", 0)
            val productosVendidos = resumen.optInt("total_productos_vendidos", 0)

            binding.tvTotalVentas.text = String.format("Bs. %.2f", totalVentas)
            binding.tvCantidadVentas.text = "$cantidadVentas ventas"
            binding.tvProductosVendidos.text = "$productosVendidos"

            // Utilidad (simplificado - 30% estimado)
            val utilidadEstimada = totalVentas * 0.30
            binding.tvUtilidadTotal.text = String.format("Bs. %.2f", utilidadEstimada)
            binding.tvPorcentajeUtilidad.text = "30%"

            // Ventas por método de pago
            val metodosPago = jsonResponse.getJSONObject("ventas_por_metodo")

            // Efectivo
            val efectivo = metodosPago.optJSONObject("efectivo")
            if (efectivo != null) {
                binding.tvVentasEfectivo.text = String.format("Bs. %.2f", efectivo.optDouble("total", 0.0))
                binding.tvPorcentajeEfectivo.text = String.format("(%.1f%%)", efectivo.optDouble("porcentaje", 0.0))
            } else {
                binding.tvVentasEfectivo.text = "Bs. 0.00"
                binding.tvPorcentajeEfectivo.text = "(0.0%)"
            }

            // Tarjeta
            val tarjeta = metodosPago.optJSONObject("tarjeta")
            if (tarjeta != null) {
                binding.tvVentasTarjeta.text = String.format("Bs. %.2f", tarjeta.optDouble("total", 0.0))
                binding.tvPorcentajeTarjeta.text = String.format("(%.1f%%)", tarjeta.optDouble("porcentaje", 0.0))
            } else {
                binding.tvVentasTarjeta.text = "Bs. 0.00"
                binding.tvPorcentajeTarjeta.text = "(0.0%)"
            }

            // QR
            val qr = metodosPago.optJSONObject("qr") ?: metodosPago.optJSONObject("qr simple")
            if (qr != null) {
                binding.tvVentasQR.text = String.format("Bs. %.2f", qr.optDouble("total", 0.0))
                binding.tvPorcentajeQR.text = String.format("(%.1f%%)", qr.optDouble("porcentaje", 0.0))
            } else {
                binding.tvVentasQR.text = "Bs. 0.00"
                binding.tvPorcentajeQR.text = "(0.0%)"
            }

            // Ventas por categoría
            val categoriasArray = jsonResponse.getJSONArray("ventas_por_categoria")
            listaCategoriasReporte.clear()

            Log.d(TAG, "📊 Procesando ${categoriasArray.length()} categorías")

            for (i in 0 until categoriasArray.length()) {
                val cat = categoriasArray.getJSONObject(i)
                listaCategoriasReporte.add(
                    CategoriaReporte(
                        categoria = cat.optString("categoria", ""),
                        numeroVentas = cat.optInt("numero_ventas", 0),
                        productosVendidos = cat.optInt("productos_vendidos", 0),
                        totalVentas = cat.optDouble("total_ventas", 0.0),
                        porcentaje = cat.optDouble("porcentaje", 0.0)
                    )
                )
            }

            categoriasAdapter.notifyDataSetChanged()

            if (listaCategoriasReporte.isEmpty()) {
                binding.recyclerCategorias.visibility = View.GONE
                binding.tvNoCategorias.visibility = View.VISIBLE
                Log.d(TAG, "⚠️ No hay categorías")
            } else {
                binding.recyclerCategorias.visibility = View.VISIBLE
                binding.tvNoCategorias.visibility = View.GONE
                Log.d(TAG, "✅ Mostrando ${listaCategoriasReporte.size} categorías")
            }

        } catch (e: Exception) {
            Log.e(TAG, "❌ Error al procesar resumen: ${e.message}", e)
            Toast.makeText(this, "❌ Error al procesar resumen", Toast.LENGTH_SHORT).show()
        }
    }

    private fun cargarTopProductos() {
        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""

                var url = "/api/reportes/top-productos?limite=10&periodo=$periodoSeleccionado"
                if (periodoSeleccionado == "personalizado" && fechaInicio != null && fechaFin != null) {
                    url += "&fecha_inicio=$fechaInicio&fecha_fin=$fechaFin"
                }

                Log.d(TAG, "🏆 Solicitando top productos: $url")

                val response = ApiHelper.realizarPeticionGETConToken(url, token)

                runOnUiThread {
                    if (response != null) {
                        try {
                            val jsonResponse = JSONObject(response)
                            val success = jsonResponse.optBoolean("success", false)

                            if (success) {
                                val productosArray = jsonResponse.getJSONArray("productos")
                                listaTopProductos.clear()

                                Log.d(TAG, "🏆 Procesando ${productosArray.length()} productos")

                                for (i in 0 until productosArray.length()) {
                                    val prod = productosArray.getJSONObject(i)
                                    listaTopProductos.add(
                                        ProductoTop(
                                            posicion = prod.optInt("posicion", i + 1),
                                            idProducto = prod.optInt("id_producto", 0),
                                            nombreProducto = prod.optString("nombre_producto", ""),
                                            codigoPerfil = prod.optString("codigo_perfil", ""),
                                            totalVendido = prod.optInt("total_vendido", 0),
                                            totalIngresos = prod.optDouble("total_ingresos", 0.0),
                                            numeroVentas = prod.optInt("numero_ventas", 0)
                                        )
                                    )
                                }

                                topProductosAdapter.notifyDataSetChanged()

                                if (listaTopProductos.isEmpty()) {
                                    binding.recyclerTopProductos.visibility = View.GONE
                                    binding.tvNoTopProductos.visibility = View.VISIBLE
                                    Log.d(TAG, "⚠️ No hay top productos")
                                } else {
                                    binding.recyclerTopProductos.visibility = View.VISIBLE
                                    binding.tvNoTopProductos.visibility = View.GONE
                                    Log.d(TAG, "✅ Mostrando ${listaTopProductos.size} productos")
                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "❌ Error al cargar top productos: ${e.message}", e)
                            Toast.makeText(this, "❌ Error al cargar top productos", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "❌ Excepción en top productos: ${e.message}", e)
                runOnUiThread {
                    Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun verDetalleCategoria(categoria: CategoriaReporte) {
        val intent = Intent(this, DetalleReporteActivity::class.java)
        intent.putExtra("categoria", categoria.categoria)
        intent.putExtra("periodo", periodoSeleccionado)
        intent.putExtra("fecha_inicio", fechaInicio)
        intent.putExtra("fecha_fin", fechaFin)
        startActivity(intent)
    }

    private fun mostrarSinDatos() {
        binding.recyclerCategorias.visibility = View.GONE
        binding.recyclerTopProductos.visibility = View.GONE
        binding.tvNoCategorias.visibility = View.VISIBLE
        binding.tvNoTopProductos.visibility = View.VISIBLE
    }

    override fun onResume() {
        super.onResume()
        cargarReportes()
    }
}

// Data classes
data class CategoriaReporte(
    val categoria: String,
    val numeroVentas: Int,
    val productosVendidos: Int,
    val totalVentas: Double,
    val porcentaje: Double
)

data class ProductoTop(
    val posicion: Int,
    val idProducto: Int,
    val nombreProducto: String,
    val codigoPerfil: String,
    val totalVendido: Int,
    val totalIngresos: Double,
    val numeroVentas: Int
)