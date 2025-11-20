package com.armin.alumiapp.productos

import android.content.SharedPreferences
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.armin.alumiapp.app.ApiHelper
import com.armin.alumiapp.app.Permisos
import com.armin.alumiapp.databinding.ActivityProductosDestacadosBinding
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors

class ProductosDestacadosActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProductosDestacadosBinding
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var productosAdapter: ProductosDestacadosAdapter

    private var miRol: String = ""
    private var listaProductosCompleta = mutableListOf<ProductoDestacado>()
    private var listaProductosFiltrada = mutableListOf<ProductoDestacado>()
    private val productosSeleccionados = mutableSetOf<Int>()

    companion object {
        private const val MAX_PRODUCTOS_DESTACADOS = 10
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityProductosDestacadosBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)
        miRol = sharedPreferences.getString("nombre_rol", "")?.lowercase() ?: ""

        // Verificar permisos (solo Admin y Gerente)
        if (!Permisos.puedeAprobarProductos(miRol)) {
            Toast.makeText(
                this,
                "❌ No tienes permiso para gestionar productos destacados",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        configurarRecyclerView()
        configurarBuscador()
        configurarBotones()

        // Cargar datos
        cargarProductosDestacadosActuales()
        cargarProductosDisponibles()
    }

    private fun configurarRecyclerView() {
        productosAdapter = ProductosDestacadosAdapter(
            listaProductosFiltrada,
            productosSeleccionados,
            onSelectionChanged = { idProducto, isChecked ->
                actualizarContador()
            },
            maxSeleccion = MAX_PRODUCTOS_DESTACADOS
        )

        binding.recyclerProductosDestacados.apply {
            layoutManager = LinearLayoutManager(this@ProductosDestacadosActivity)
            adapter = productosAdapter
        }
    }

    private fun configurarBuscador() {
        binding.etBuscarDestacados.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                filtrarProductos(s.toString())
            }
        })
    }

    private fun filtrarProductos(query: String) {
        listaProductosFiltrada.clear()

        if (query.isEmpty()) {
            listaProductosFiltrada.addAll(listaProductosCompleta)
        } else {
            val queryLower = query.lowercase()
            listaProductosFiltrada.addAll(
                listaProductosCompleta.filter {
                    it.nombreProducto.lowercase().contains(queryLower) ||
                            it.codigoPerfil.lowercase().contains(queryLower)
                }
            )
        }

        productosAdapter.notifyDataSetChanged()
        mostrarOcultarVistas()
    }

    private fun configurarBotones() {
        binding.btnGuardarDestacados.setOnClickListener {
            if (productosSeleccionados.isEmpty()) {
                Toast.makeText(this, "⚠️ Selecciona al menos un producto", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            mostrarDialogoConfirmacion()
        }

        binding.btnCancelar.setOnClickListener {
            finish()
        }
    }

    /**
     * 🔥 PASO 1: Cargar productos YA destacados
     */
    private fun cargarProductosDestacadosActuales() {
        Executors.newSingleThreadExecutor().execute {
            try {
                // Endpoint público (sin token)
                val response = ApiHelper.realizarPeticionGET("/api/productos/destacados")

                runOnUiThread {
                    if (response != null) {
                        try {
                            val jsonResponse = JSONObject(response)
                            val productosArray = jsonResponse.optJSONArray("productos") ?: JSONArray()

                            productosSeleccionados.clear()
                            for (i in 0 until productosArray.length()) {
                                val prod = productosArray.getJSONObject(i)
                                val idProducto = prod.optInt("id_producto", 0)
                                if (idProducto > 0) {
                                    productosSeleccionados.add(idProducto)
                                }
                            }

                            android.util.Log.d("ProductosDestacados",
                                "✅ Destacados actuales cargados: $productosSeleccionados")

                            actualizarContador()
                            productosAdapter.notifyDataSetChanged()
                        } catch (e: Exception) {
                            android.util.Log.e("ProductosDestacados",
                                "❌ Error al parsear destacados: ${e.message}")
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("ProductosDestacados",
                    "❌ Error al cargar destacados: ${e.message}")
            }
        }
    }

    /**
     * 🔥 PASO 2: Cargar productos disponibles (TODOS los aprobados)
     * Mostramos TODOS los aprobados, pero marcamos los que ya están destacados
     */
    private fun cargarProductosDisponibles() {
        binding.progressBar.visibility = View.VISIBLE
        binding.recyclerProductosDestacados.visibility = View.GONE
        binding.tvNoProductos.visibility = View.GONE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""

                // 🔥 IMPORTANTE: Usar /api/productos/listar para obtener TODOS
                val response = ApiHelper.realizarPeticionGETConToken(
                    "/api/productos/listar",
                    token
                )

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE

                    if (response != null) {
                        try {
                            val jsonResponse = JSONObject(response)
                            val success = jsonResponse.optBoolean("success", false)

                            if (success) {
                                val productosArray = jsonResponse.optJSONArray("productos") ?: JSONArray()
                                listaProductosCompleta.clear()

                                // Cargar SOLO productos APROBADOS
                                for (i in 0 until productosArray.length()) {
                                    val prod = productosArray.getJSONObject(i)
                                    val estadoAprobacion = prod.optString("estado_aprobacion", "")

                                    if (estadoAprobacion.lowercase() == "aprobado") {
                                        listaProductosCompleta.add(
                                            ProductoDestacado(
                                                idProducto = prod.optInt("id_producto", 0),
                                                nombreProducto = prod.optString("nombre_producto", ""),
                                                codigoPerfil = prod.optString("codigo_perfil", ""),
                                                precio = prod.optDouble("precio", 0.0),
                                                fotoProducto = prod.optString("foto_producto", null)
                                            )
                                        )
                                    }
                                }

                                android.util.Log.d("ProductosDestacados",
                                    "✅ ${listaProductosCompleta.size} productos aprobados cargados")

                                listaProductosFiltrada.clear()
                                listaProductosFiltrada.addAll(listaProductosCompleta)
                                productosAdapter.notifyDataSetChanged()
                            } else {
                                val message = jsonResponse.optString("message", "Error desconocido")
                                Toast.makeText(this, "⚠️ $message", Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: Exception) {
                            Toast.makeText(this, "❌ Error al procesar: ${e.message}", Toast.LENGTH_SHORT).show()
                            android.util.Log.e("ProductosDestacados", "❌ Error: ${e.message}")
                        }
                    } else {
                        Toast.makeText(this, "❌ Error de conexión", Toast.LENGTH_SHORT).show()
                    }

                    mostrarOcultarVistas()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    android.util.Log.e("ProductosDestacados", "❌ Excepción: ${e.message}")
                }
            }
        }
    }

    private fun mostrarOcultarVistas() {
        if (listaProductosFiltrada.isEmpty()) {
            binding.recyclerProductosDestacados.visibility = View.GONE
            binding.tvNoProductos.visibility = View.VISIBLE
            binding.tvNoProductos.text = "❌ No hay productos aprobados disponibles"
        } else {
            binding.recyclerProductosDestacados.visibility = View.VISIBLE
            binding.tvNoProductos.visibility = View.GONE
        }
    }

    private fun actualizarContador() {
        val texto = "${productosSeleccionados.size}/$MAX_PRODUCTOS_DESTACADOS productos seleccionados"
        binding.tvContadorSeleccionados.text = texto
    }

    private fun mostrarDialogoConfirmacion() {
        val mensaje = """
            ¿Confirmar selección de productos destacados?
            
            📊 Total seleccionados: ${productosSeleccionados.size}
            
            Estos productos aparecerán en la pantalla principal de la aplicación.
        """.trimIndent()

        AlertDialog.Builder(this).apply {
            setTitle("⭐ Guardar Destacados")
            setMessage(mensaje)
            setPositiveButton("Guardar") { dialog, _ ->
                guardarProductosDestacados()
                dialog.dismiss()
            }
            setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            create()
            show()
        }
    }

    /**
     * 🔥 GUARDAR DESTACADOS con lógica diferencial
     */
    private fun guardarProductosDestacados() {
        if (productosSeleccionados.isEmpty()) {
            Toast.makeText(this, "⚠️ Selecciona al menos un producto", Toast.LENGTH_SHORT).show()
            return
        }

        binding.progressBar.visibility = View.VISIBLE
        binding.btnGuardarDestacados.isEnabled = false

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""
                var exitosos = 0
                var errores = 0

                // 🔥 PASO 1: Obtener destacados actuales del servidor
                val responseActuales = ApiHelper.realizarPeticionGET("/api/productos/destacados")
                val destacadosActuales = mutableSetOf<Int>()

                if (responseActuales != null) {
                    try {
                        val jsonActuales = JSONObject(responseActuales)
                        val productosArray = jsonActuales.optJSONArray("productos") ?: JSONArray()
                        for (i in 0 until productosArray.length()) {
                            val prod = productosArray.getJSONObject(i)
                            destacadosActuales.add(prod.optInt("id_producto", 0))
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("ProductosDestacados",
                            "Error al obtener actuales: ${e.message}")
                    }
                }

                android.util.Log.d("ProductosDestacados",
                    "Destacados actuales del servidor: $destacadosActuales")
                android.util.Log.d("ProductosDestacados",
                    "Nuevos seleccionados: $productosSeleccionados")

                // 🔥 PASO 2: Calcular diferencias
                val productosAQuitar = destacadosActuales - productosSeleccionados
                val productosAMarcar = productosSeleccionados - destacadosActuales

                android.util.Log.d("ProductosDestacados", "A quitar: $productosAQuitar")
                android.util.Log.d("ProductosDestacados", "A marcar: $productosAMarcar")

                // 🔥 PASO 3: Quitar los que ya NO están seleccionados
                productosAQuitar.forEach { idProducto ->
                    val datos = mapOf("id_producto" to idProducto.toString())
                    val response = ApiHelper.realizarPeticionPOSTConToken(
                        "/api/productos/quitar-destacado",
                        datos,
                        token
                    )
                    if (response?.optBoolean("success") == true) {
                        android.util.Log.d("ProductosDestacados", "✅ Quitado: $idProducto")
                    }
                }

                // Esperar un momento si hubo cambios
                if (productosAQuitar.isNotEmpty()) {
                    Thread.sleep(300)
                }

                // 🔥 PASO 4: Marcar los NUEVOS productos
                productosAMarcar.forEach { idProducto ->
                    val datos = mapOf("id_producto" to idProducto.toString())

                    val response = ApiHelper.realizarPeticionPOSTConToken(
                        "/api/productos/marcar-destacado",
                        datos,
                        token
                    )

                    if (response != null && response.optBoolean("success", false)) {
                        exitosos++
                        android.util.Log.d("ProductosDestacados", "✅ Marcado: $idProducto")
                    } else {
                        errores++
                        val mensaje = response?.optString("message", "Sin respuesta")
                        android.util.Log.e("ProductosDestacados", "❌ Error en $idProducto: $mensaje")
                    }
                }

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    binding.btnGuardarDestacados.isEnabled = true

                    val totalCambios = productosAQuitar.size + productosAMarcar.size

                    if (totalCambios == 0) {
                        Toast.makeText(
                            this,
                            "ℹ️ No hay cambios que guardar",
                            Toast.LENGTH_SHORT
                        ).show()
                        finish()
                    } else if (exitosos > 0 || productosAQuitar.isNotEmpty()) {
                        val mensaje = buildString {
                            if (productosAQuitar.isNotEmpty()) {
                                append("🗑️ ${productosAQuitar.size} removidos\n")
                            }
                            if (exitosos > 0) {
                                append("✅ $exitosos agregados")
                            }
                            if (errores > 0) {
                                append("\n⚠️ $errores errores")
                            }
                        }

                        Toast.makeText(this, mensaje.trim(), Toast.LENGTH_LONG).show()
                        finish()
                    } else {
                        Toast.makeText(
                            this,
                            "❌ No se pudo guardar: $errores errores",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    binding.btnGuardarDestacados.isEnabled = true
                    Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_LONG).show()
                    android.util.Log.e("ProductosDestacados", "Excepción: ${e.message}", e)
                }
            }
        }
    }

    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }
}