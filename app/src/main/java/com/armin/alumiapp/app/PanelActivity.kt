package com.armin.alumiapp.app

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.armin.alumiapp.carrito.CarritoActivity
import com.armin.alumiapp.ofertas.OfertasActivity
import com.armin.alumiapp.clientes.ClientesActivity
import com.armin.alumiapp.compras.ComprasActivity
import com.armin.alumiapp.databinding.ActivityPanelBinding
import com.armin.alumiapp.envios.EnviosActivity
import com.armin.alumiapp.inventario.InventarioActivity
import com.armin.alumiapp.productos.ProductosActivity
import com.armin.alumiapp.usuarios.UsuariosActivity
import com.armin.alumiapp.reportes.ReportesActivity
import com.armin.alumiapp.ventas.VentasActivity

class PanelActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPanelBinding
    private lateinit var sharedPreferences: SharedPreferences
    private var nombreRol: String = ""
    private var nombreCompleto: String = ""

    // Mapa de permisos según rol
    private val permisosRoles = mapOf(
        "administrador" to listOf(0, 1, 2, 3, 4, 5, 6 ), // Todos
        "gerente" to listOf(0, 1, 2, 3, 4, 5, 6), // Todos
        "cajero" to listOf(0, 2, 3, 4, 6), // clientes, productos, ventas, inventario, reportes
        "encargado_almacen" to listOf(3, 4), // ventas, inventario,
        "repartidor" to listOf(3) // ventas, envíos
    )

    // Índices de los iconos
    // 0: Clientes, 1: Usuarios, 2: Productos, 3: Ventas,
    // 4: Inventario, 5: Ofertas, 6: Reportes

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityPanelBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)

        // Obtener datos del usuario
        nombreCompleto = sharedPreferences.getString("nombre_completo", "Usuario") ?: "Usuario"
        nombreRol = sharedPreferences.getString("nombre_rol", "") ?: ""

        // Mostrar bienvenida
        val rolFormateado = nombreRol.replace("_", " ").replaceFirstChar { it.uppercase() }
        binding.welcomeText.text = "Bienvenido, $nombreCompleto\nRol: $rolFormateado"

        // Configurar permisos visuales según rol
        configurarPermisosVisuales()

        // Configurar clicks en los iconos
        configurarClicksIconos()

        // Botón cerrar sesión
        binding.btnCerrarSesion.setOnClickListener {
            mostrarDialogoCerrarSesion()
        }

        // Manejar botón atrás
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                mostrarDialogoCerrarSesion()
            }
        })
    }

    private fun configurarPermisosVisuales() {
        // Normalizar el nombre del rol (quitar espacios, convertir a minúsculas)
        val rolNormalizado = nombreRol.lowercase().replace(" ", "_").trim()

        // Obtener permisos del rol actual
        val permisosActuales = permisosRoles[rolNormalizado] ?: listOf()

        // Lista de todos los iconos en orden
        val iconos = listOf(
            binding.imageClientes,      // 0
            binding.imageUsuarios,      // 1
            binding.imageProductos,     // 2
            binding.imageVentas,        // 3
            binding.imageInventario,    // 4
            binding.imageOfertas,       // 5
            binding.imageReportes       // 6
        )

        // Aplicar permisos visuales
        iconos.forEachIndexed { index, imageView ->
            if (permisosActuales.contains(index)) {
                // Tiene permiso: icono normal y habilitado
                imageView.alpha = 1.0f
                imageView.isEnabled = true
            } else {
                // No tiene permiso: icono apagado y deshabilitado
                imageView.alpha = 0.3f
                imageView.isEnabled = false
            }
        }
    }

    private fun configurarClicksIconos() {
        // Normalizar el nombre del rol
        val rolNormalizado = nombreRol.lowercase().replace(" ", "_").trim()
        val permisosActuales = permisosRoles[rolNormalizado] ?: listOf()

        // Clientes (índice 0)
        binding.imageClientes.setOnClickListener {
            if (permisosActuales.contains(0)) {
                irASeccion(ClientesActivity::class.java)
            } else {
                mostrarSinPermiso()
            }
        }

        // Usuarios (índice 1)
        binding.imageUsuarios.setOnClickListener {
            if (permisosActuales.contains(1)) {
                irASeccion(UsuariosActivity::class.java)
            } else {
                mostrarSinPermiso()
            }
        }

        // Productos (índice 2)
        binding.imageProductos.setOnClickListener {
            if (permisosActuales.contains(2)) {
                irASeccion(ProductosActivity::class.java)
            } else {
                mostrarSinPermiso()
            }
        }

        // Ventas (índice 3)
        binding.imageVentas.setOnClickListener {
            if (permisosActuales.contains(3)) {
                irASeccion(VentasActivity::class.java)
            } else {
                mostrarSinPermiso()
            }
        }


        // Inventario (índice 4)
        binding.imageInventario.setOnClickListener {
            if (permisosActuales.contains(4)) {
                irASeccion(InventarioActivity::class.java)
            } else {
                mostrarSinPermiso()
            }
        }

        // ofertas (índice 5)
        binding.imageOfertas.setOnClickListener {
            if (permisosActuales.contains(5)) {
                irASeccion(OfertasActivity::class.java)
            } else {
                mostrarSinPermiso()
            }
        }

        // Reportes (índice 6)
        binding.imageReportes.setOnClickListener {
            if (permisosActuales.contains(6)) {
                irASeccion(ReportesActivity::class.java)
            } else {
                mostrarSinPermiso()
            }
        }
    }

    private fun irASeccion(activityClass: Class<*>) {
        val intent = Intent(this, activityClass)
        startActivity(intent)
    }

    private fun mostrarSinPermiso() {
        Toast.makeText(
            this,
            "No tienes permiso para acceder a esta sección",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun mostrarDialogoCerrarSesion() {
        AlertDialog.Builder(this)
            .setTitle("Cerrar Sesión")
            .setMessage("¿Estás seguro de que deseas cerrar sesión?")
            .setPositiveButton("Sí") { dialog, _ ->
                cerrarSesion()
                dialog.dismiss()
            }
            .setNegativeButton("No") { dialog, _ ->
                dialog.dismiss()
            }
            .create()
            .show()
    }

    private fun cerrarSesion() {
        // Limpiar SharedPreferences
        val editor = sharedPreferences.edit()
        editor.clear()
        editor.apply()

        Toast.makeText(this, "Sesión cerrada", Toast.LENGTH_SHORT).show()

        // Volver al Login
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}