package com.armin.alumiapp.app

object Permisos {

    // Tipos de usuario
    const val ADMINISTRADOR = "administrador"
    const val GERENTE = "gerente"
    const val CAJERO = "cajero"
    const val ENCARGADO_ALMACEN = "encargado_almacen"
    const val REPARTIDOR = "repartidor"
    const val CLIENTE_MINORISTA = "cliente_minorista"
    const val CLIENTE_MAYORISTA = "cliente_mayorista"

    // ==================== PERMISOS DE CLIENTES ====================

    fun puedeAccederClientes(tipoUsuario: String): Boolean {
        return when (tipoUsuario.lowercase()) {
            ADMINISTRADOR, GERENTE, CAJERO, CLIENTE_MINORISTA, CLIENTE_MAYORISTA, ENCARGADO_ALMACEN -> true
            REPARTIDOR -> false
            else -> false
        }
    }

    fun puedeCrearClientes(tipoUsuario: String): Boolean {
        return when (tipoUsuario.lowercase()) {
            ADMINISTRADOR, GERENTE, CAJERO -> true
            else -> false
        }
    }

    fun puedeVerListaClientes(tipoUsuario: String): Boolean {
        return when (tipoUsuario.lowercase()) {
            ADMINISTRADOR, GERENTE, CAJERO -> true
            CLIENTE_MINORISTA, CLIENTE_MAYORISTA, ENCARGADO_ALMACEN -> true
            else -> false
        }
    }

    fun puedeEditarClientes(tipoUsuario: String): Boolean {
        return when (tipoUsuario.lowercase()) {
            ADMINISTRADOR, CAJERO -> true
            else -> false
        }
    }

    fun puedeEliminarClientes(tipoUsuario: String): Boolean {
        return tipoUsuario.lowercase() == ADMINISTRADOR
    }

    // ==================== PERMISOS DE USUARIOS ====================

    fun puedeAccederUsuarios(tipoUsuario: String): Boolean {
        return when (tipoUsuario.lowercase()) {
            ADMINISTRADOR, GERENTE, CAJERO, CLIENTE_MINORISTA, CLIENTE_MAYORISTA, ENCARGADO_ALMACEN -> true
            REPARTIDOR -> false
            else -> false
        }
    }

    fun puedeCrearUsuarios(tipoUsuario: String): Boolean {
        return when (tipoUsuario.lowercase()) {
            ADMINISTRADOR, GERENTE -> true
            else -> false
        }
    }

    fun puedeAsignarRoles(tipoUsuario: String): Boolean {
        return tipoUsuario.lowercase() == ADMINISTRADOR
    }

    fun puedeAsignarRolAdmin(tipoUsuario: String): Boolean {
        return tipoUsuario.lowercase() == ADMINISTRADOR
    }

    fun puedeVerListaUsuarios(tipoUsuario: String): Boolean {
        return when (tipoUsuario.lowercase()) {
            ADMINISTRADOR, GERENTE, CAJERO, CLIENTE_MINORISTA, CLIENTE_MAYORISTA, ENCARGADO_ALMACEN -> true
            else -> false
        }
    }

    fun puedeEditarUsuarios(tipoUsuario: String): Boolean {
        return tipoUsuario.lowercase() == ADMINISTRADOR
    }

    fun puedeEliminarUsuarios(tipoUsuario: String): Boolean {
        return tipoUsuario.lowercase() == ADMINISTRADOR
    }

    fun puedeCambiarRoles(tipoUsuario: String): Boolean {
        return tipoUsuario.lowercase() == ADMINISTRADOR
    }

    fun puedeCambiarPropioRol(tipoUsuario: String): Boolean {
        return tipoUsuario.lowercase() == ADMINISTRADOR
    }

    // ==================== PERMISOS GENERALES ====================

    fun puedeEditarPropioPerfil(tipoUsuario: String): Boolean {
        return true
    }

    fun puedeSubirFotoPerfil(tipoUsuario: String): Boolean {
        return true
    }

    fun puedeVerFotosPerfil(tipoUsuario: String): Boolean {
        return true
    }

    fun esCliente(tipoUsuario: String): Boolean {
        return tipoUsuario.lowercase() in listOf(CLIENTE_MINORISTA, CLIENTE_MAYORISTA)
    }

    fun esUsuarioInterno(tipoUsuario: String): Boolean {
        return tipoUsuario.lowercase() in listOf(
            ADMINISTRADOR, GERENTE, CAJERO, ENCARGADO_ALMACEN, REPARTIDOR
        )
    }

    // ==================== MENSAJES Y UTILIDADES ====================

    fun obtenerNombreRol(tipoUsuario: String): String {
        return when (tipoUsuario.lowercase()) {
            ADMINISTRADOR -> "👑 Administrador"
            GERENTE -> "📊 Gerente"
            CAJERO -> "💰 Cajero"
            ENCARGADO_ALMACEN -> "📦 Encargado de Almacén"
            REPARTIDOR -> "🚚 Repartidor"
            CLIENTE_MINORISTA -> "🛒 Cliente Minorista"
            CLIENTE_MAYORISTA -> "🏢 Cliente Mayorista"
            else -> "❓ Sin Rol Asignado"
        }
    }

    fun obtenerDescripcionPermisos(tipoUsuario: String): String {
        return when (tipoUsuario.lowercase()) {
            ADMINISTRADOR -> """
                ✅ Acceso completo al sistema
                ✅ Crear, editar y eliminar usuarios y clientes
                ✅ Asignar y cambiar roles (incluido administrador)
                ✅ Gestión total de permisos
            """.trimIndent()

            GERENTE -> """
                ✅ Crear usuarios (sin asignar rol)
                ✅ Ver lista de usuarios y clientes
                ❌ NO puede asignar roles (solo admin)
                ❌ NO puede editar ni eliminar usuarios
                ✅ Puede editar su propio perfil
                ❌ NO puede cambiar su propio rol
            """.trimIndent()

            CAJERO -> """
                ✅ Ver y editar clientes
                ✅ Ver lista de usuarios
                ✅ Editar su propio perfil
                ❌ NO puede cambiar su rol
                ❌ NO puede crear o eliminar usuarios
            """.trimIndent()

            ENCARGADO_ALMACEN -> """
                ✅ Gestión de inventario
                ✅ Ver su perfil y lista de usuarios
                ✅ Editar su propio perfil
                ❌ NO puede cambiar su rol
            """.trimIndent()

            REPARTIDOR -> """
                ⚠️ Acceso muy limitado
                ✅ Solo puede editar su propio perfil
                ❌ NO tiene acceso a módulos de gestión
                ❌ NO puede cambiar su rol
            """.trimIndent()

            CLIENTE_MINORISTA, CLIENTE_MAYORISTA -> """
                ✅ Ver lista de usuarios
                ✅ Editar su propio perfil
                ❌ NO puede cambiar su rol
                ❌ Acceso limitado al sistema
            """.trimIndent()

            else -> "❌ Rol no reconocido o sin asignar"
        }
    }

    fun obtenerRolesDisponibles(tipoUsuario: String): List<Pair<String, String>> {
        return when (tipoUsuario.lowercase()) {
            ADMINISTRADOR -> listOf(
                "Administrador" to ADMINISTRADOR,
                "Gerente" to GERENTE,
                "Cajero" to CAJERO,
                "Encargado de Almacén" to ENCARGADO_ALMACEN,
                "Repartidor" to REPARTIDOR
            )
            GERENTE -> emptyList()
            else -> emptyList()
        }
    }

    fun obtenerResumenPermisosUsuarios(tipoUsuario: String): String {
        return when (tipoUsuario.lowercase()) {
            ADMINISTRADOR -> "👑 Acceso completo: Crear, Editar, Eliminar, Asignar todos los roles"
            GERENTE -> "📊 Crear usuarios (sin asignar rol) | Ver lista | Solo lectura"
            CAJERO -> "💰 Ver lista | Solo lectura"
            CLIENTE_MINORISTA, CLIENTE_MAYORISTA -> "🛒 Ver lista | Solo lectura"
            ENCARGADO_ALMACEN -> "📦 Ver lista | Solo lectura"
            REPARTIDOR -> "🚚 Sin acceso"
            else -> "❓ Sin permisos"
        }
    }

    fun obtenerMensajeRestriccionGerente(): String {
        return """
            ⚠️ Restricción de Gerente
            
            Como Gerente, puedes:
            ✅ Crear nuevos usuarios
            ✅ Registrar su información básica
            
            Pero NO puedes:
            ❌ Asignar roles a los usuarios
            ❌ Crear administradores
            
            📋 Los usuarios que registres quedarán 
            sin rol asignado hasta que un 
            Administrador les asigne uno.
            
            💡 Contacta a un Administrador para 
            asignar roles a los usuarios.
        """.trimIndent()
    }

    // ==================== PERMISOS DE PRODUCTOS ====================

    fun puedeAccederProductos(rol: String): Boolean {
        return when (rol.lowercase()) {
            ADMINISTRADOR,
            GERENTE,
            ENCARGADO_ALMACEN,
            CAJERO,
            REPARTIDOR -> true
            else -> false
        }
    }

    fun puedeCrearProductos(rol: String): Boolean {
        return when (rol.lowercase()) {
            ADMINISTRADOR,
            GERENTE,
            ENCARGADO_ALMACEN -> true
            else -> false
        }
    }

    fun puedeVerListaProductos(rol: String): Boolean {
        return puedeAccederProductos(rol)
    }

    fun puedeEditarProductos(rol: String): Boolean {
        return when (rol.lowercase()) {
            ADMINISTRADOR,
            GERENTE,
            ENCARGADO_ALMACEN -> true
            else -> false
        }
    }

    fun puedeEliminarProductos(rol: String): Boolean {
        return rol.lowercase() == ADMINISTRADOR
    }

    fun puedeVerDetallesProductos(rol: String): Boolean {
        return puedeAccederProductos(rol)
    }

    fun puedeGestionarInventario(rol: String): Boolean {
        return when (rol.lowercase()) {
            ADMINISTRADOR,
            GERENTE,
            ENCARGADO_ALMACEN -> true
            else -> false
        }
    }

    fun puedeAprobarProductos(rol: String): Boolean {
        return when (rol.lowercase()) {
            ADMINISTRADOR,
            GERENTE -> true
            else -> false
        }
    }

    fun puedeVerProductosPendientes(rol: String): Boolean {
        return when (rol.lowercase()) {
            ADMINISTRADOR,
            GERENTE,
            ENCARGADO_ALMACEN -> true
            else -> false
        }
    }

    fun obtenerMensajeAprobacionProductos(rol: String): String {
        return when (rol.lowercase()) {
            ADMINISTRADOR, GERENTE -> """
                ✅ Como ${obtenerNombreRol(rol)}, puedes:
                • Ver todos los productos pendientes
                • Aprobar productos para el catálogo
                • Rechazar productos con motivo
                • Editar productos en cualquier estado
                ${if (rol.lowercase() == ADMINISTRADOR) "• Eliminar productos permanentemente" else ""}
            """.trimIndent()

            ENCARGADO_ALMACEN -> """
                ℹ️ Como Encargado de Almacén:
                • Puedes crear y editar productos
                • Al editar, el producto vuelve a PENDIENTE
                • NO puedes aprobar tus propios productos
                • NO puedes eliminar productos
                • Espera aprobación de Admin/Gerente
            """.trimIndent()

            else -> """
                ❌ No tienes permisos para ver productos pendientes
            """.trimIndent()
        }
    }

    fun obtenerResumenPermisosProductos(rol: String): String {
        return when (rol.lowercase()) {
            ADMINISTRADOR -> "👑 Crear, Editar, Aprobar, ELIMINAR | Gestión completa"
            GERENTE -> "📊 Crear, Editar, Aprobar | NO puede eliminar"
            ENCARGADO_ALMACEN -> "📦 Crear, Editar | Ver pendientes | NO puede aprobar ni eliminar"
            CAJERO -> "💰 Ver productos | Solo lectura"
            REPARTIDOR -> "🚚 Ver productos | Solo lectura"
            else -> "❓ Sin permisos de productos"
        }
    }

    fun obtenerTablaPermisosProductos(): String {
        return """
            📋 PERMISOS DE PRODUCTOS:
            
            ┌─────────────────┬──────┬─────────┬──────────┬──────────┬──────────┐
            │ Acción          │ Admin│ Gerente │ Encarg.  │ Cajero   │ Repart.  │
            ├─────────────────┼──────┼─────────┼──────────┼──────────┼──────────┤
            │ Ver Detalles    │  ✅  │   ✅    │    ✅    │    ✅    │    ✅    │
            │ Crear           │  ✅  │   ✅    │    ✅    │    ❌    │    ❌    │
            │ Editar          │  ✅  │   ✅    │    ✅    │    ❌    │    ❌    │
            │ Aprobar/Rechazar│  ✅  │   ✅    │    ❌    │    ❌    │    ❌    │
            │ Eliminar        │  ✅  │   ❌    │    ❌    │    ❌    │    ❌    │
            └─────────────────┴──────┴─────────┴──────────┴──────────┴──────────┘
            
            ⚠️ NOTA IMPORTANTE:
            • Al EDITAR un producto APROBADO, vuelve a estado PENDIENTE
            • Solo Admin/Gerente pueden aprobar nuevamente
            • Solo ADMINISTRADOR puede eliminar productos
        """.trimIndent()
    }

    // ==================== PERMISOS DE VENTAS ====================

    /**
     * Verificar si puede acceder al módulo de ventas
     * Solo: Administrador, Gerente y Cajero
     */
    fun puedeVerVentas(rol: String): Boolean {
        return when (rol.lowercase()) {
            ADMINISTRADOR,
            GERENTE,
            CAJERO -> true
            else -> false
        }
    }

    /**
     * Verificar si puede crear/realizar ventas
     * Solo: Administrador, Gerente y Cajero
     */
    fun puedeCrearVentas(rol: String): Boolean {
        return when (rol.lowercase()) {
            ADMINISTRADOR,
            GERENTE,
            CAJERO -> true
            else -> false
        }
    }

    /**
     * ✅ NUEVA: Verificar si puede confirmar pagos recibidos (cambiar COMPLETADO → PAGADO)
     * Solo: Administrador, Gerente y Cajero
     * Esta función se usa cuando el usuario confirma que recibió el pago físicamente
     */
    fun puedeConfirmarPagosRecibidos(rol: String): Boolean {
        return when (rol.lowercase()) {
            ADMINISTRADOR,
            GERENTE,
            CAJERO -> true
            else -> false
        }
    }

    /**
     * Verificar si puede aprobar pagos pendientes (cambiar PENDIENTE → PAGADO)
     * Solo: Administrador, Gerente y Cajero
     */
    fun puedeAprobarPagos(rol: String): Boolean {
        return when (rol.lowercase()) {
            ADMINISTRADOR,
            GERENTE,
            CAJERO -> true
            else -> false
        }
    }

    /**
     * Verificar si puede cancelar ventas
     * Solo: Administrador y Gerente
     */
    fun puedeCancelarVentas(rol: String): Boolean {
        return when (rol.lowercase()) {
            ADMINISTRADOR,
            GERENTE -> true
            else -> false
        }
    }

    /**
     * Verificar si puede generar comprobantes
     * Solo: Administrador, Gerente y Cajero
     */
    fun puedeGenerarComprobantes(rol: String): Boolean {
        return when (rol.lowercase()) {
            ADMINISTRADOR,
            GERENTE,
            CAJERO -> true
            else -> false
        }
    }

    /**
     * Verificar si puede ver detalles completos de ventas
     * Solo: Administrador, Gerente y Cajero
     */
    fun puedeVerDetallesVentas(rol: String): Boolean {
        return puedeVerVentas(rol)
    }

    /**
     * Verificar si puede ver estadísticas de ventas
     * Solo: Administrador, Gerente y Cajero
     */
    fun puedeVerEstadisticasVentas(rol: String): Boolean {
        return when (rol.lowercase()) {
            ADMINISTRADOR,
            GERENTE,
            CAJERO -> true
            else -> false
        }
    }

    /**
     * Obtener resumen de permisos de ventas
     */
    fun obtenerResumenPermisosVentas(rol: String): String {
        return when (rol.lowercase()) {
            ADMINISTRADOR -> "👑 Ver, Crear, Aprobar, Confirmar, Cancelar | Acceso completo a ventas"
            GERENTE -> "📊 Ver, Crear, Aprobar, Confirmar, Cancelar | Gestión completa de ventas"
            CAJERO -> "💰 Ver, Crear, Aprobar, Confirmar | Generar comprobantes"
            ENCARGADO_ALMACEN -> "📦 Sin acceso al módulo de ventas"
            REPARTIDOR -> "🚚 Sin acceso al módulo de ventas"
            else -> "❓ Sin permisos de ventas"
        }
    }

    /**
     * ✅ ACTUALIZADO: Obtener mensaje explicativo sobre permisos de ventas
     */
    fun obtenerMensajePermisosVentas(rol: String): String {
        return when (rol.lowercase()) {
            ADMINISTRADOR, GERENTE -> """
                ✅ Como ${obtenerNombreRol(rol)}, puedes:
                • Ver todas las ventas del sistema
                • Crear nuevas ventas
                • Aprobar pagos PENDIENTES
                • Confirmar pagos COMPLETADOS (recibidos físicamente)
                • Rechazar/Cancelar ventas
                • Generar comprobantes
                • Ver estadísticas completas
                
                ℹ️ Estados de venta:
                • PENDIENTE → Esperando validación inicial
                • COMPLETADO → Venta lista, falta confirmar pago
                • PAGADO → Pago confirmado (aparece en reportes)
                • CANCELADO → Venta cancelada
            """.trimIndent()

            CAJERO -> """
                ✅ Como Cajero, puedes:
                • Ver todas las ventas
                • Realizar ventas
                • Aprobar pagos PENDIENTES
                • Confirmar pagos COMPLETADOS
                • Generar comprobantes
                • Ver estadísticas de ventas
                
                ⚠️ Solo Admin/Gerente pueden cancelar ventas
            """.trimIndent()

            else -> """
                ❌ No tienes acceso al módulo de ventas.
                Contacta a un Administrador o Gerente.
            """.trimIndent()
        }
    }

    /**
     * ✅ ACTUALIZADO: Obtener tabla de permisos de ventas
     */
    fun obtenerTablaPermisosVentas(): String {
        return """
            📋 PERMISOS DE VENTAS:
            
            ┌──────────────────┬──────┬─────────┬──────────┬──────────┐
            │ Acción           │ Admin│ Gerente │ Cajero   │ Otros    │
            ├──────────────────┼──────┼─────────┼──────────┼──────────┤
            │ Ver Ventas       │  ✅  │   ✅    │    ✅    │    ❌    │
            │ Crear Ventas     │  ✅  │   ✅    │    ✅    │    ❌    │
            │ Aprobar Pagos    │  ✅  │   ✅    │    ✅    │    ❌    │
            │ Confirmar Pagos  │  ✅  │   ✅    │    ✅    │    ❌    │
            │ Cancelar Ventas  │  ✅  │   ✅    │    ❌    │    ❌    │
            │ Ver Estadísticas │  ✅  │   ✅    │    ✅    │    ❌    │
            │ Comprobantes     │  ✅  │   ✅    │    ✅    │    ❌    │
            └──────────────────┴──────┴─────────┴──────────┴──────────┘
            
            ⚠️ ESTADOS DE VENTA Y ACCIONES:
            
            1. PENDIENTE (⏳)
               • Pago pendiente de validación inicial
               • Botones: [APROBAR] [RECHAZAR]
               • Al aprobar → PAGADO
            
            2. COMPLETADO (📦)
               • Venta completada, esperando confirmación de pago físico
               • Botón: [CONFIRMAR PAGO RECIBIDO]
               • Al confirmar → PAGADO
            
            3. PAGADO (✅)
               • Pago confirmado y registrado
               • Aparece en reportes y estadísticas
               • No se puede modificar
            
            4. CANCELADO (❌)
               • Venta cancelada
               • Stock devuelto automáticamente
               • Solo Admin/Gerente pueden cancelar
            
            💡 IMPORTANTE:
            • Solo las ventas PAGADAS cuentan en reportes
            • Al confirmar pago, la venta aparece en estadísticas
            • Los botones desaparecen después de aprobar/confirmar
        """.trimIndent()
    }

    /**
     * ✅ NUEVA: Obtener mensaje de ayuda para estados de venta
     */
    fun obtenerMensajeEstadosVenta(): String {
        return """
            📊 FLUJO DE ESTADOS DE VENTA:
            
            1️⃣ PENDIENTE (⏳)
               └─ Validación inicial del pago
               └─ Acción: APROBAR o RECHAZAR
               └─ Si apruebas → PAGADO
            
            2️⃣ COMPLETADO (📦)
               └─ Venta lista, falta confirmar pago físico
               └─ Acción: CONFIRMAR PAGO RECIBIDO
               └─ Al confirmar → PAGADO
            
            3️⃣ PAGADO (✅)
               └─ Pago confirmado
               └─ Aparece en reportes
               └─ Estado final
            
            4️⃣ CANCELADO (❌)
               └─ Venta cancelada
               └─ Stock devuelto
               └─ Estado final
            
            ⚠️ Recuerda: Solo las ventas PAGADAS se cuentan
            en los reportes y estadísticas del sistema.
        """.trimIndent()
    }

}