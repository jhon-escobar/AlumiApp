package com.armin.alumiapp.usuarios

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.armin.alumiapp.app.Permisos
import com.armin.alumiapp.databinding.ActivityUsuariosBinding

class UsuariosActivity : AppCompatActivity() {

    private lateinit var binding: ActivityUsuariosBinding
    private lateinit var sharedPreferences: SharedPreferences
    private var miRol: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityUsuariosBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)
        miRol = sharedPreferences.getString("nombre_rol", "")?.lowercase() ?: ""

        // Verificar acceso al módulo (Repartidor NO tiene acceso)
        if (!Permisos.puedeAccederUsuarios(miRol)) {
            Toast.makeText(this, "No tienes acceso a este módulo", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        configurarVisibilidadBotones()
        configurarBotones()
    }

    private fun configurarVisibilidadBotones() {
        // Botón Registrar Usuario: Solo Admin y Gerente
        if (Permisos.puedeCrearUsuarios(miRol)) {
            binding.btnRegistrarUsuario.visibility = View.VISIBLE
        } else {
            binding.btnRegistrarUsuario.visibility = View.GONE
        }

        // Botón Ver Usuarios: Todos los que tienen acceso
        binding.btnVerUsuarios.visibility = View.VISIBLE
    }

    private fun configurarBotones() {
        // Botón Registrar Usuario
        binding.btnRegistrarUsuario.setOnClickListener {
            if (Permisos.puedeCrearUsuarios(miRol)) {
                val intent = Intent(this, RegistrarUsuarioActivity::class.java)
                startActivity(intent)
            } else {
                Toast.makeText(this, "No tienes permiso para registrar usuarios", Toast.LENGTH_SHORT).show()
            }
        }

        // Botón Ver Usuarios
        binding.btnVerUsuarios.setOnClickListener {
            if (Permisos.puedeVerListaUsuarios(miRol)) {
                val intent = Intent(this, ListaUsuariosActivity::class.java)
                startActivity(intent)
            } else {
                Toast.makeText(this, "No tienes permiso para ver usuarios", Toast.LENGTH_SHORT).show()
            }
        }

        // Botón Volver
        binding.btnVolver.setOnClickListener {
            finish()
        }
    }

    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }
}