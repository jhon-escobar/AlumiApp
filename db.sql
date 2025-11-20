-- phpMyAdmin SQL Dump
-- version 5.2.3
-- https://www.phpmyadmin.net/
--
-- Servidor: 127.0.0.1
-- Tiempo de generación: 09-11-2025 a las 22:26:53
-- Versión del servidor: 10.4.32-MariaDB
-- Versión de PHP: 8.2.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Base de datos: `aluminnova_db`
--

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `carrito`
--

CREATE TABLE `carrito` (
  `id_carrito` int(11) NOT NULL,
  `id_usuario` int(11) NOT NULL COMMENT 'ID del usuario (puede ser empleado o cliente)',
  `tipo_usuario` enum('empleado','cliente') NOT NULL DEFAULT 'cliente' COMMENT 'Tipo de usuario',
  `id_producto` int(11) NOT NULL COMMENT 'ID del producto',
  `cantidad` int(11) NOT NULL DEFAULT 1 COMMENT 'Cantidad del producto',
  `precio_unitario` decimal(10,2) NOT NULL COMMENT 'Precio al momento de agregar',
  `fecha_agregado` datetime DEFAULT current_timestamp() COMMENT 'Fecha de agregación',
  `fecha_modificacion` datetime DEFAULT current_timestamp() ON UPDATE current_timestamp() COMMENT 'Última modificación'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Carrito de compras de usuarios';

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `categorias_productos`
--

CREATE TABLE `categorias_productos` (
  `id_categoria` int(11) NOT NULL,
  `nombre_categoria` varchar(100) NOT NULL,
  `fecha_creacion` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `categorias_productos`
--

INSERT INTO `categorias_productos` (`id_categoria`, `nombre_categoria`, `fecha_creacion`) VALUES
(1, 'ANGULARES', '2025-10-27 14:47:01'),
(2, 'TUBOS', '2025-10-29 20:10:04'),
(3, 'CUARTO RONDON', '2025-10-29 20:13:06');

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `clientes`
--

CREATE TABLE `clientes` (
  `id_cliente` int(11) NOT NULL,
  `username` varchar(50) NOT NULL,
  `password` varchar(255) NOT NULL,
  `email` varchar(100) NOT NULL,
  `nombre_completo` varchar(150) NOT NULL,
  `telefono` varchar(20) DEFAULT NULL,
  `direccion` text DEFAULT NULL,
  `tipo_cliente` varchar(50) DEFAULT 'minorista',
  `foto_perfil` varchar(255) DEFAULT NULL,
  `fecha_registro` timestamp NOT NULL DEFAULT current_timestamp(),
  `fecha_modificacion` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  `ultimo_acceso` timestamp NULL DEFAULT NULL,
  `activo` tinyint(1) DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `clientes`
--

INSERT INTO `clientes` (`id_cliente`, `username`, `password`, `email`, `nombre_completo`, `telefono`, `direccion`, `tipo_cliente`, `foto_perfil`, `fecha_registro`, `fecha_modificacion`, `ultimo_acceso`, `activo`) VALUES
(1, 'korina', 'scrypt:32768:8:1$IRxKIdEjjMMLZYS2$ee962be5a558920e793f5a34b81b8e79574871d9e694bf55471726535855a15037d4a784aeb4348a49915c4a4a7830100e35543d88d5a7dc90fe8b8bb6b91b46', 'korina@gmail.com', 'korina clemente', '74249534', 'otawa n11', 'minorista', 'cliente_a9ff75b529d84cc28a2838ccdb55f17f.jpg', '2025-10-19 20:19:42', '2025-10-20 03:22:04', '2025-10-19 20:19:54', 1),
(2, 'daysi', 'scrypt:32768:8:1$4vl3zllsXDiBOfxh$a162dd788d007a27757b2e2e3a324ee0a874410b1bedcaa4f0ddefa2b36bf11b2a92ac20f5ed853b1adfc012827e02396d8c63553ab635ee3ad022e450dd0c38', 'daysi@gmail.com', 'daysi clemente isla', '777777', 'calle otawa', 'mayorista', 'cliente_8ef257518b40459caff8df0bd4322ff0.jpg', '2025-10-19 21:53:50', '2025-11-09 20:57:07', '2025-11-09 20:57:07', 1),
(3, 'mauricio', 'scrypt:32768:8:1$nugVzkl6LJKnh0vD$e0a1f7e30d323731fa4b5cfda7f8e79503ba9bb243dc9655679479a6efc46d1a32a674e1f21d66ac97c9d985dbf3c74e39171fe1ede2b56e6ea5e98c35f65c92', 'mauricio@gmail.com', 'mauricio figueroa', '9750546484', 'otawa 11', 'mayorista', 'cliente_bb3f7304e32544359e701fd2dfe39130.jpg', '2025-10-19 21:57:33', '2025-10-21 14:04:15', '2025-10-20 02:32:45', 1),
(4, 'hdhdhd@gmail.com', 'scrypt:32768:8:1$uQQqBHwLaDuAbl7t$6524c489797f202da5510bee8c45734461dd1412478088f29eedd687436508f20b839266583dd75a3a20978aea26cd00d29f1f007cf3c88ae18e94d3c123f66d', 'celso1@gmail.com', 'paolo velasco', '1234567', 'loa', 'minorista', NULL, '2025-10-21 14:06:41', '2025-10-21 14:12:52', '2025-10-21 14:12:17', 1);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `compras`
--

CREATE TABLE `compras` (
  `id_compra` int(11) NOT NULL,
  `codigo_compra` varchar(50) NOT NULL COMMENT 'Código único de la compra (ORD-YYYYMMDD-XXXX)',
  `id_usuario` int(11) NOT NULL COMMENT 'ID del usuario que realiza la compra',
  `tipo_usuario` enum('empleado','cliente') NOT NULL DEFAULT 'cliente' COMMENT 'Tipo de usuario',
  `metodo_pago` varchar(50) NOT NULL COMMENT 'Método de pago utilizado',
  `estado_pago` enum('PENDIENTE','PAGADO','CANCELADO') NOT NULL DEFAULT 'PENDIENTE',
  `total` decimal(10,2) NOT NULL COMMENT 'Total de la compra',
  `comprobante_pago` varchar(255) DEFAULT NULL COMMENT 'Archivo del comprobante de pago',
  `fecha_compra` datetime DEFAULT current_timestamp() COMMENT 'Fecha de creación de la compra',
  `fecha_pago` datetime DEFAULT NULL COMMENT 'Fecha en que se confirmó el pago',
  `fecha_modificacion` datetime DEFAULT current_timestamp() ON UPDATE current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Compras realizadas por usuarios';

--
-- Volcado de datos para la tabla `compras`
--

INSERT INTO `compras` (`id_compra`, `codigo_compra`, `id_usuario`, `tipo_usuario`, `metodo_pago`, `estado_pago`, `total`, `comprobante_pago`, `fecha_compra`, `fecha_pago`, `fecha_modificacion`) VALUES
(1, 'ORD-20251109-5155', 4, 'empleado', 'QR Simple', 'PAGADO', 100.00, NULL, '2025-11-09 08:48:16', '2025-11-09 08:48:46', '2025-11-09 08:48:46'),
(2, 'ORD-20251109-4184', 2, 'cliente', 'QR Simple', 'PAGADO', 106.00, NULL, '2025-11-09 09:14:30', '2025-11-09 09:14:35', '2025-11-09 09:14:35'),
(3, 'ORD-20251109-6099', 2, 'cliente', 'QR Simple', 'PAGADO', 262.00, NULL, '2025-11-09 16:11:50', '2025-11-09 16:11:58', '2025-11-09 16:11:58'),
(4, 'ORD-20251109-1555', 2, 'cliente', 'QR Simple', '', 150.00, NULL, '2025-11-09 16:53:17', NULL, '2025-11-09 16:53:23'),
(5, 'ORD-20251109-8791', 2, 'cliente', 'QR Simple', '', 156.00, NULL, '2025-11-09 16:57:31', NULL, '2025-11-09 16:57:37');

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `detalle_compras`
--

CREATE TABLE `detalle_compras` (
  `id_detalle` int(11) NOT NULL,
  `id_compra` int(11) NOT NULL COMMENT 'ID de la compra',
  `id_producto` int(11) NOT NULL COMMENT 'ID del producto',
  `cantidad` int(11) NOT NULL DEFAULT 1 COMMENT 'Cantidad comprada',
  `precio_unitario` decimal(10,2) NOT NULL COMMENT 'Precio unitario al momento de la compra',
  `subtotal` decimal(10,2) NOT NULL COMMENT 'Subtotal (precio_unitario * cantidad)',
  `fecha_registro` datetime DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Detalle de productos por compra';

--
-- Volcado de datos para la tabla `detalle_compras`
--

INSERT INTO `detalle_compras` (`id_detalle`, `id_compra`, `id_producto`, `cantidad`, `precio_unitario`, `subtotal`, `fecha_registro`) VALUES
(1, 1, 1, 2, 50.00, 100.00, '2025-11-09 08:48:16'),
(2, 2, 1, 1, 50.00, 50.00, '2025-11-09 09:14:30'),
(3, 2, 2, 1, 56.00, 56.00, '2025-11-09 09:14:30'),
(4, 3, 1, 2, 50.00, 100.00, '2025-11-09 16:11:50'),
(5, 3, 2, 2, 56.00, 112.00, '2025-11-09 16:11:50'),
(6, 3, 3, 1, 50.00, 50.00, '2025-11-09 16:11:50'),
(7, 4, 1, 1, 50.00, 50.00, '2025-11-09 16:53:17'),
(8, 4, 3, 2, 50.00, 100.00, '2025-11-09 16:53:17'),
(9, 5, 1, 1, 50.00, 50.00, '2025-11-09 16:57:31'),
(10, 5, 2, 1, 56.00, 56.00, '2025-11-09 16:57:31'),
(11, 5, 3, 1, 50.00, 50.00, '2025-11-09 16:57:31');

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `perfiles`
--

CREATE TABLE `perfiles` (
  `id_perfil` int(11) NOT NULL,
  `nombre` varchar(100) NOT NULL,
  `descripcion` text DEFAULT NULL,
  `imagen` varchar(255) DEFAULT NULL,
  `fecha_creacion` datetime DEFAULT NULL,
  `activo` tinyint(1) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `productos`
--

CREATE TABLE `productos` (
  `id_producto` int(11) NOT NULL,
  `categoria` varchar(100) NOT NULL,
  `nombre_producto` varchar(150) NOT NULL,
  `codigo_perfil` varchar(50) NOT NULL,
  `lado_a` varchar(20) NOT NULL,
  `lado_b` varchar(20) NOT NULL,
  `lado_c` varchar(20) DEFAULT NULL,
  `lado_d` varchar(20) DEFAULT NULL,
  `precio` decimal(10,2) NOT NULL,
  `stock` int(11) DEFAULT 0,
  `descripcion` text DEFAULT NULL,
  `foto_producto` text DEFAULT NULL,
  `estado_aprobacion` enum('pendiente','aprobado','rechazado') DEFAULT 'pendiente',
  `motivo_rechazo` text DEFAULT NULL,
  `comentario_edicion` text DEFAULT NULL,
  `id_usuario_registro` int(11) NOT NULL,
  `fecha_registro` timestamp NOT NULL DEFAULT current_timestamp(),
  `id_usuario_modificacion` int(11) DEFAULT NULL,
  `fecha_modificacion` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  `id_usuario_aprobacion` int(11) DEFAULT NULL,
  `fecha_aprobacion` timestamp NULL DEFAULT NULL,
  `activo` tinyint(1) DEFAULT 1,
  `es_destacado` tinyint(1) DEFAULT 0,
  `orden_destacado` int(11) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `productos`
--

INSERT INTO `productos` (`id_producto`, `categoria`, `nombre_producto`, `codigo_perfil`, `lado_a`, `lado_b`, `lado_c`, `lado_d`, `precio`, `stock`, `descripcion`, `foto_producto`, `estado_aprobacion`, `motivo_rechazo`, `comentario_edicion`, `id_usuario_registro`, `fecha_registro`, `id_usuario_modificacion`, `fecha_modificacion`, `id_usuario_aprobacion`, `fecha_aprobacion`, `activo`, `es_destacado`, `orden_destacado`) VALUES
(1, 'ANGULARES', 'ANGULARES 13X13', '101 - 13 X 13', '13', '13', '14', '15', 50.00, 43, 'de aluminio', 'http://10.70.145.55:5000/uploads/products/prod_1fa7ac33b30941fdb7a38be26352468a.jpg', 'aprobado', NULL, '', 4, '2025-10-27 14:48:55', 3, '2025-11-09 20:57:31', 4, '2025-10-27 14:49:19', 1, 1, 3),
(2, 'TUBOS', 'TUBOS 25 X 25', '202 - 25 X 25', '25', '50', '', '', 56.00, 11, 'de aluminio', 'http://192.168.0.14:5000/uploads/products/prod_79ae1a0ea082483680dfbc7ef0c9b3ac.jpg', 'aprobado', NULL, NULL, 4, '2025-10-29 20:11:58', NULL, '2025-11-09 20:57:31', 4, '2025-10-29 20:12:18', 1, 1, 2),
(3, 'CUARTO RONDON', 'CUARTO RONDON 25 X 25', '280 - 25 X 25', '25', '25', '', '', 50.00, 8, 'aluminio', 'http://192.168.0.14:5000/uploads/products/prod_310b4d6a7401482581c51993e34b4db6.jpg', 'aprobado', NULL, NULL, 4, '2025-10-29 20:14:39', NULL, '2025-11-09 20:57:31', 4, '2025-10-29 20:14:49', 1, 1, 4);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `roles`
--

CREATE TABLE `roles` (
  `id_rol` int(11) NOT NULL,
  `nombre_rol` varchar(50) NOT NULL,
  `descripcion` text DEFAULT NULL,
  `fecha_creacion` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `roles`
--

INSERT INTO `roles` (`id_rol`, `nombre_rol`, `descripcion`, `fecha_creacion`) VALUES
(1, 'administrador', 'Acceso completo al sistema', '2025-10-19 20:11:05'),
(2, 'gerente', 'Puede crear usuarios pero NO asignar roles', '2025-10-19 20:11:05'),
(3, 'cajero', 'Gestión de ventas y clientes', '2025-10-19 20:11:05'),
(4, 'encargado_almacen', 'Gestión de inventario y compras', '2025-10-19 20:11:05'),
(5, 'repartidor', 'Gestión de envíos', '2025-10-19 20:11:05'),
(6, 'sin_rol', 'Usuario sin rol asignado', '2025-10-19 20:11:05');

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `usuarios`
--

CREATE TABLE `usuarios` (
  `id_usuario` int(11) NOT NULL,
  `username` varchar(50) NOT NULL,
  `password` varchar(255) NOT NULL,
  `email` varchar(100) NOT NULL,
  `nombre_completo` varchar(150) NOT NULL,
  `telefono` varchar(20) DEFAULT NULL,
  `direccion` text DEFAULT NULL,
  `id_rol` int(11) DEFAULT NULL,
  `tipo_usuario` varchar(50) DEFAULT 'sin_rol',
  `foto_perfil` varchar(255) DEFAULT NULL,
  `fecha_registro` timestamp NOT NULL DEFAULT current_timestamp(),
  `fecha_modificacion` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  `ultimo_acceso` timestamp NULL DEFAULT NULL,
  `activo` tinyint(1) DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `usuarios`
--

INSERT INTO `usuarios` (`id_usuario`, `username`, `password`, `email`, `nombre_completo`, `telefono`, `direccion`, `id_rol`, `tipo_usuario`, `foto_perfil`, `fecha_registro`, `fecha_modificacion`, `ultimo_acceso`, `activo`) VALUES
(3, 'daysi1', 'scrypt:32768:8:1$ZKeL8sdkjEhvLNi8$f9b3ca23ba249c1519865417f79b19ca7157010873853a3ecdb674fffe672093595eb83b0494c0ea0d1488dd3dc175da540731195d240975b11ecded8574eec4', 'daysi1@gmail.com', 'daysi1 clemente', '777777', 'otawa 11', 2, 'gerente', 'user_00d09d9b61dd402e9b73a732b21d481d.jpg', '2025-10-19 22:01:43', '2025-10-28 00:13:46', '2025-10-28 00:13:46', 1),
(4, 'admin@aluminnova.com', 'scrypt:32768:8:1$VbCrHkmUIJBYX9zB$a592273efa5bd90fd9edd4926ad36a8946dbf192a83e81ed0226413524cfd483bd0cfb0b4c617df7981e905dac916bb281eb4b60c72241f7e533d6892a880dc9', 'admin@aluminnova.com', 'Administrador Sistema', '+591 70000000', 'Oficina Central AluminNova', 1, 'administrador', 'user_9fc140d6ebba489fbc47385c1b96aaa4.jpg', '2025-10-20 21:06:05', '2025-11-09 20:57:56', '2025-11-09 20:57:56', 1),
(5, 'jhoni@gmail.com', 'scrypt:32768:8:1$qS6KbGtnSGqJLa62$8e876e6223949d9fb7702588ce964b3cecea209d8cd330791494653d0acf1f706379282dd6f207446d5ff9e1d190743477854737d06db4e2cc22afc425c9449a', 'jhon@gmail.com', 'jhon jhon', '8787887', 'ooo', 1, 'administrador', NULL, '2025-10-22 23:59:04', '2025-10-27 23:57:13', NULL, 1),
(6, 'maria@gmail.com', 'scrypt:32768:8:1$5snqyADNlehBeNSf$e49b248cf9350e754c5c727e58bfcb9f00233142f15a4821a730da20f46dc7f3a20d2a3b15d3b8b28ff87cb1598aef52352307443d07386dae5dd811e6838cc4', 'maria@gmail.com', 'maria bellido', '73414437', 'canda', 5, 'repartidor', NULL, '2025-10-23 01:30:43', '2025-10-23 01:30:43', NULL, 1);

-- --------------------------------------------------------

--
-- Estructura Stand-in para la vista `vista_productos_aprobados`
-- (Véase abajo para la vista actual)
--
CREATE TABLE `vista_productos_aprobados` (
`id_producto` int(11)
,`categoria` varchar(100)
,`nombre_producto` varchar(150)
,`codigo_perfil` varchar(50)
,`lado_a` varchar(20)
,`lado_b` varchar(20)
,`lado_c` varchar(20)
,`lado_d` varchar(20)
,`precio` decimal(10,2)
,`stock` int(11)
,`descripcion` text
,`foto_producto` text
,`estado_aprobacion` enum('pendiente','aprobado','rechazado')
,`motivo_rechazo` text
,`comentario_edicion` text
,`id_usuario_registro` int(11)
,`nombre_usuario_registro` varchar(150)
,`fecha_registro` timestamp
,`id_usuario_modificacion` int(11)
,`nombre_usuario_modificacion` varchar(150)
,`fecha_modificacion` timestamp
,`id_usuario_aprobacion` int(11)
,`nombre_usuario_aprobacion` varchar(150)
,`fecha_aprobacion` timestamp
,`activo` tinyint(1)
);

-- --------------------------------------------------------

--
-- Estructura Stand-in para la vista `vista_productos_completa`
-- (Véase abajo para la vista actual)
--
CREATE TABLE `vista_productos_completa` (
`id_producto` int(11)
,`categoria` varchar(100)
,`nombre_producto` varchar(150)
,`codigo_perfil` varchar(50)
,`lado_a` varchar(20)
,`lado_b` varchar(20)
,`lado_c` varchar(20)
,`lado_d` varchar(20)
,`precio` decimal(10,2)
,`stock` int(11)
,`descripcion` text
,`foto_producto` text
,`estado_aprobacion` enum('pendiente','aprobado','rechazado')
,`motivo_rechazo` text
,`comentario_edicion` text
,`id_usuario_registro` int(11)
,`nombre_usuario_registro` varchar(150)
,`fecha_registro` timestamp
,`id_usuario_modificacion` int(11)
,`nombre_usuario_modificacion` varchar(150)
,`fecha_modificacion` timestamp
,`id_usuario_aprobacion` int(11)
,`nombre_usuario_aprobacion` varchar(150)
,`fecha_aprobacion` timestamp
,`activo` tinyint(1)
);

-- --------------------------------------------------------

--
-- Estructura Stand-in para la vista `vista_productos_mas_vendidos`
-- (Véase abajo para la vista actual)
--
CREATE TABLE `vista_productos_mas_vendidos` (
`id_producto` int(11)
,`nombre_producto` varchar(150)
,`codigo_perfil` varchar(50)
,`categoria` varchar(100)
,`precio` decimal(10,2)
,`stock` int(11)
,`total_vendido` decimal(32,0)
,`total_ingresos` decimal(32,2)
,`numero_ventas` bigint(21)
,`foto_producto` text
);

-- --------------------------------------------------------

--
-- Estructura Stand-in para la vista `vista_productos_pendientes`
-- (Véase abajo para la vista actual)
--
CREATE TABLE `vista_productos_pendientes` (
`id_producto` int(11)
,`categoria` varchar(100)
,`nombre_producto` varchar(150)
,`codigo_perfil` varchar(50)
,`lado_a` varchar(20)
,`lado_b` varchar(20)
,`lado_c` varchar(20)
,`lado_d` varchar(20)
,`precio` decimal(10,2)
,`stock` int(11)
,`descripcion` text
,`foto_producto` text
,`estado_aprobacion` enum('pendiente','aprobado','rechazado')
,`motivo_rechazo` text
,`comentario_edicion` text
,`id_usuario_registro` int(11)
,`nombre_usuario_registro` varchar(150)
,`fecha_registro` timestamp
,`id_usuario_modificacion` int(11)
,`nombre_usuario_modificacion` varchar(150)
,`fecha_modificacion` timestamp
,`id_usuario_aprobacion` int(11)
,`nombre_usuario_aprobacion` varchar(150)
,`fecha_aprobacion` timestamp
,`activo` tinyint(1)
);

-- --------------------------------------------------------

--
-- Estructura Stand-in para la vista `vista_productos_rechazados`
-- (Véase abajo para la vista actual)
--
CREATE TABLE `vista_productos_rechazados` (
`id_producto` int(11)
,`categoria` varchar(100)
,`nombre_producto` varchar(150)
,`codigo_perfil` varchar(50)
,`lado_a` varchar(20)
,`lado_b` varchar(20)
,`lado_c` varchar(20)
,`lado_d` varchar(20)
,`precio` decimal(10,2)
,`stock` int(11)
,`descripcion` text
,`foto_producto` text
,`estado_aprobacion` enum('pendiente','aprobado','rechazado')
,`motivo_rechazo` text
,`comentario_edicion` text
,`id_usuario_registro` int(11)
,`nombre_usuario_registro` varchar(150)
,`fecha_registro` timestamp
,`id_usuario_modificacion` int(11)
,`nombre_usuario_modificacion` varchar(150)
,`fecha_modificacion` timestamp
,`id_usuario_aprobacion` int(11)
,`nombre_usuario_aprobacion` varchar(150)
,`fecha_aprobacion` timestamp
,`activo` tinyint(1)
);

-- --------------------------------------------------------

--
-- Estructura Stand-in para la vista `vista_reporte_completo`
-- (Véase abajo para la vista actual)
--
CREATE TABLE `vista_reporte_completo` (
`id_compra` int(11)
,`codigo_compra` varchar(50)
,`fecha_compra` datetime
,`metodo_pago` varchar(50)
,`estado_pago` enum('PENDIENTE','PAGADO','CANCELADO')
,`total` decimal(10,2)
,`id_producto` int(11)
,`nombre_producto` varchar(150)
,`codigo_perfil` varchar(50)
,`categoria` varchar(100)
,`cantidad` int(11)
,`precio_unitario` decimal(10,2)
,`subtotal` decimal(10,2)
,`nombre_cliente` varchar(150)
);

-- --------------------------------------------------------

--
-- Estructura Stand-in para la vista `vista_ventas_por_categoria`
-- (Véase abajo para la vista actual)
--
CREATE TABLE `vista_ventas_por_categoria` (
`categoria` varchar(100)
,`numero_ventas` bigint(21)
,`productos_vendidos` decimal(32,0)
,`total_ventas` decimal(32,2)
,`precio_promedio` decimal(14,6)
);

-- --------------------------------------------------------

--
-- Estructura Stand-in para la vista `vista_ventas_por_fecha`
-- (Véase abajo para la vista actual)
--
CREATE TABLE `vista_ventas_por_fecha` (
`fecha` date
,`total_ventas` bigint(21)
,`total_productos_vendidos` decimal(32,0)
,`total_ingresos` decimal(32,2)
,`metodo_pago` varchar(50)
,`estado_pago` enum('PENDIENTE','PAGADO','CANCELADO')
);

-- --------------------------------------------------------

--
-- Estructura Stand-in para la vista `vista_ventas_por_metodo_pago`
-- (Véase abajo para la vista actual)
--
CREATE TABLE `vista_ventas_por_metodo_pago` (
`metodo_pago` varchar(50)
,`cantidad_transacciones` bigint(21)
,`total_ventas` decimal(32,2)
,`promedio_venta` decimal(14,6)
);

--
-- Índices para tablas volcadas
--

--
-- Indices de la tabla `carrito`
--
ALTER TABLE `carrito`
  ADD PRIMARY KEY (`id_carrito`),
  ADD UNIQUE KEY `uk_carrito_usuario_producto` (`id_usuario`,`tipo_usuario`,`id_producto`),
  ADD KEY `idx_usuario` (`id_usuario`,`tipo_usuario`),
  ADD KEY `idx_producto` (`id_producto`),
  ADD KEY `idx_fecha` (`fecha_agregado`),
  ADD KEY `idx_carrito_usuario_activo` (`id_usuario`,`tipo_usuario`,`fecha_agregado`);

--
-- Indices de la tabla `categorias_productos`
--
ALTER TABLE `categorias_productos`
  ADD PRIMARY KEY (`id_categoria`),
  ADD UNIQUE KEY `nombre_categoria` (`nombre_categoria`);

--
-- Indices de la tabla `clientes`
--
ALTER TABLE `clientes`
  ADD PRIMARY KEY (`id_cliente`),
  ADD UNIQUE KEY `username` (`username`),
  ADD UNIQUE KEY `email` (`email`),
  ADD KEY `idx_username_cliente` (`username`),
  ADD KEY `idx_email_cliente` (`email`),
  ADD KEY `idx_tipo_cliente` (`tipo_cliente`),
  ADD KEY `idx_activo_cliente` (`activo`);

--
-- Indices de la tabla `compras`
--
ALTER TABLE `compras`
  ADD PRIMARY KEY (`id_compra`),
  ADD UNIQUE KEY `codigo_compra` (`codigo_compra`),
  ADD KEY `idx_usuario` (`id_usuario`,`tipo_usuario`),
  ADD KEY `idx_codigo` (`codigo_compra`),
  ADD KEY `idx_estado` (`estado_pago`),
  ADD KEY `idx_fecha` (`fecha_compra`),
  ADD KEY `idx_compras_fecha_estado` (`fecha_compra`,`estado_pago`),
  ADD KEY `idx_compras_tipo_usuario` (`tipo_usuario`,`id_usuario`);

--
-- Indices de la tabla `detalle_compras`
--
ALTER TABLE `detalle_compras`
  ADD PRIMARY KEY (`id_detalle`),
  ADD KEY `idx_compra` (`id_compra`),
  ADD KEY `idx_producto` (`id_producto`),
  ADD KEY `idx_detalle_compra_fecha` (`id_compra`,`fecha_registro`);

--
-- Indices de la tabla `perfiles`
--
ALTER TABLE `perfiles`
  ADD PRIMARY KEY (`id_perfil`),
  ADD UNIQUE KEY `nombre` (`nombre`);

--
-- Indices de la tabla `productos`
--
ALTER TABLE `productos`
  ADD PRIMARY KEY (`id_producto`),
  ADD UNIQUE KEY `codigo_perfil` (`codigo_perfil`),
  ADD KEY `idx_categoria` (`categoria`),
  ADD KEY `idx_codigo_perfil` (`codigo_perfil`),
  ADD KEY `idx_estado_aprobacion` (`estado_aprobacion`),
  ADD KEY `idx_usuario_registro` (`id_usuario_registro`),
  ADD KEY `idx_activo` (`activo`),
  ADD KEY `id_usuario_modificacion` (`id_usuario_modificacion`),
  ADD KEY `id_usuario_aprobacion` (`id_usuario_aprobacion`),
  ADD KEY `idx_destacados` (`es_destacado`,`orden_destacado`);

--
-- Indices de la tabla `roles`
--
ALTER TABLE `roles`
  ADD PRIMARY KEY (`id_rol`),
  ADD UNIQUE KEY `nombre_rol` (`nombre_rol`);

--
-- Indices de la tabla `usuarios`
--
ALTER TABLE `usuarios`
  ADD PRIMARY KEY (`id_usuario`),
  ADD UNIQUE KEY `username` (`username`),
  ADD UNIQUE KEY `email` (`email`),
  ADD KEY `id_rol` (`id_rol`),
  ADD KEY `idx_username` (`username`),
  ADD KEY `idx_email` (`email`),
  ADD KEY `idx_tipo_usuario` (`tipo_usuario`),
  ADD KEY `idx_activo` (`activo`);

--
-- AUTO_INCREMENT de las tablas volcadas
--

--
-- AUTO_INCREMENT de la tabla `carrito`
--
ALTER TABLE `carrito`
  MODIFY `id_carrito` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=12;

--
-- AUTO_INCREMENT de la tabla `categorias_productos`
--
ALTER TABLE `categorias_productos`
  MODIFY `id_categoria` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=4;

--
-- AUTO_INCREMENT de la tabla `clientes`
--
ALTER TABLE `clientes`
  MODIFY `id_cliente` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=5;

--
-- AUTO_INCREMENT de la tabla `compras`
--
ALTER TABLE `compras`
  MODIFY `id_compra` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=6;

--
-- AUTO_INCREMENT de la tabla `detalle_compras`
--
ALTER TABLE `detalle_compras`
  MODIFY `id_detalle` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=12;

--
-- AUTO_INCREMENT de la tabla `perfiles`
--
ALTER TABLE `perfiles`
  MODIFY `id_perfil` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT de la tabla `productos`
--
ALTER TABLE `productos`
  MODIFY `id_producto` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=14;

--
-- AUTO_INCREMENT de la tabla `roles`
--
ALTER TABLE `roles`
  MODIFY `id_rol` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=7;

--
-- AUTO_INCREMENT de la tabla `usuarios`
--
ALTER TABLE `usuarios`
  MODIFY `id_usuario` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=7;

-- --------------------------------------------------------

--
-- Estructura para la vista `vista_productos_aprobados`
--
DROP TABLE IF EXISTS `vista_productos_aprobados`;

CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `vista_productos_aprobados`  AS SELECT `vista_productos_completa`.`id_producto` AS `id_producto`, `vista_productos_completa`.`categoria` AS `categoria`, `vista_productos_completa`.`nombre_producto` AS `nombre_producto`, `vista_productos_completa`.`codigo_perfil` AS `codigo_perfil`, `vista_productos_completa`.`lado_a` AS `lado_a`, `vista_productos_completa`.`lado_b` AS `lado_b`, `vista_productos_completa`.`lado_c` AS `lado_c`, `vista_productos_completa`.`lado_d` AS `lado_d`, `vista_productos_completa`.`precio` AS `precio`, `vista_productos_completa`.`stock` AS `stock`, `vista_productos_completa`.`descripcion` AS `descripcion`, `vista_productos_completa`.`foto_producto` AS `foto_producto`, `vista_productos_completa`.`estado_aprobacion` AS `estado_aprobacion`, `vista_productos_completa`.`motivo_rechazo` AS `motivo_rechazo`, `vista_productos_completa`.`comentario_edicion` AS `comentario_edicion`, `vista_productos_completa`.`id_usuario_registro` AS `id_usuario_registro`, `vista_productos_completa`.`nombre_usuario_registro` AS `nombre_usuario_registro`, `vista_productos_completa`.`fecha_registro` AS `fecha_registro`, `vista_productos_completa`.`id_usuario_modificacion` AS `id_usuario_modificacion`, `vista_productos_completa`.`nombre_usuario_modificacion` AS `nombre_usuario_modificacion`, `vista_productos_completa`.`fecha_modificacion` AS `fecha_modificacion`, `vista_productos_completa`.`id_usuario_aprobacion` AS `id_usuario_aprobacion`, `vista_productos_completa`.`nombre_usuario_aprobacion` AS `nombre_usuario_aprobacion`, `vista_productos_completa`.`fecha_aprobacion` AS `fecha_aprobacion`, `vista_productos_completa`.`activo` AS `activo` FROM `vista_productos_completa` WHERE `vista_productos_completa`.`estado_aprobacion` = 'aprobado' ;

-- --------------------------------------------------------

--
-- Estructura para la vista `vista_productos_completa`
--
DROP TABLE IF EXISTS `vista_productos_completa`;

CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `vista_productos_completa`  AS SELECT `p`.`id_producto` AS `id_producto`, `p`.`categoria` AS `categoria`, `p`.`nombre_producto` AS `nombre_producto`, `p`.`codigo_perfil` AS `codigo_perfil`, `p`.`lado_a` AS `lado_a`, `p`.`lado_b` AS `lado_b`, `p`.`lado_c` AS `lado_c`, `p`.`lado_d` AS `lado_d`, `p`.`precio` AS `precio`, `p`.`stock` AS `stock`, `p`.`descripcion` AS `descripcion`, `p`.`foto_producto` AS `foto_producto`, `p`.`estado_aprobacion` AS `estado_aprobacion`, `p`.`motivo_rechazo` AS `motivo_rechazo`, `p`.`comentario_edicion` AS `comentario_edicion`, `p`.`id_usuario_registro` AS `id_usuario_registro`, `ur`.`nombre_completo` AS `nombre_usuario_registro`, `p`.`fecha_registro` AS `fecha_registro`, `p`.`id_usuario_modificacion` AS `id_usuario_modificacion`, `um`.`nombre_completo` AS `nombre_usuario_modificacion`, `p`.`fecha_modificacion` AS `fecha_modificacion`, `p`.`id_usuario_aprobacion` AS `id_usuario_aprobacion`, `ua`.`nombre_completo` AS `nombre_usuario_aprobacion`, `p`.`fecha_aprobacion` AS `fecha_aprobacion`, `p`.`activo` AS `activo` FROM (((`productos` `p` left join `usuarios` `ur` on(`p`.`id_usuario_registro` = `ur`.`id_usuario`)) left join `usuarios` `um` on(`p`.`id_usuario_modificacion` = `um`.`id_usuario`)) left join `usuarios` `ua` on(`p`.`id_usuario_aprobacion` = `ua`.`id_usuario`)) WHERE `p`.`activo` = 1 ;

-- --------------------------------------------------------

--
-- Estructura para la vista `vista_productos_mas_vendidos`
--
DROP TABLE IF EXISTS `vista_productos_mas_vendidos`;

CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `vista_productos_mas_vendidos`  AS SELECT `p`.`id_producto` AS `id_producto`, `p`.`nombre_producto` AS `nombre_producto`, `p`.`codigo_perfil` AS `codigo_perfil`, `p`.`categoria` AS `categoria`, `p`.`precio` AS `precio`, `p`.`stock` AS `stock`, sum(`dc`.`cantidad`) AS `total_vendido`, sum(`dc`.`subtotal`) AS `total_ingresos`, count(distinct `dc`.`id_compra`) AS `numero_ventas`, `p`.`foto_producto` AS `foto_producto` FROM ((`productos` `p` join `detalle_compras` `dc` on(`p`.`id_producto` = `dc`.`id_producto`)) join `compras` `c` on(`dc`.`id_compra` = `c`.`id_compra`)) WHERE `c`.`estado_pago` = 'PAGADO' GROUP BY `p`.`id_producto` ORDER BY sum(`dc`.`cantidad`) DESC ;

-- --------------------------------------------------------

--
-- Estructura para la vista `vista_productos_pendientes`
--
DROP TABLE IF EXISTS `vista_productos_pendientes`;

CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `vista_productos_pendientes`  AS SELECT `vista_productos_completa`.`id_producto` AS `id_producto`, `vista_productos_completa`.`categoria` AS `categoria`, `vista_productos_completa`.`nombre_producto` AS `nombre_producto`, `vista_productos_completa`.`codigo_perfil` AS `codigo_perfil`, `vista_productos_completa`.`lado_a` AS `lado_a`, `vista_productos_completa`.`lado_b` AS `lado_b`, `vista_productos_completa`.`lado_c` AS `lado_c`, `vista_productos_completa`.`lado_d` AS `lado_d`, `vista_productos_completa`.`precio` AS `precio`, `vista_productos_completa`.`stock` AS `stock`, `vista_productos_completa`.`descripcion` AS `descripcion`, `vista_productos_completa`.`foto_producto` AS `foto_producto`, `vista_productos_completa`.`estado_aprobacion` AS `estado_aprobacion`, `vista_productos_completa`.`motivo_rechazo` AS `motivo_rechazo`, `vista_productos_completa`.`comentario_edicion` AS `comentario_edicion`, `vista_productos_completa`.`id_usuario_registro` AS `id_usuario_registro`, `vista_productos_completa`.`nombre_usuario_registro` AS `nombre_usuario_registro`, `vista_productos_completa`.`fecha_registro` AS `fecha_registro`, `vista_productos_completa`.`id_usuario_modificacion` AS `id_usuario_modificacion`, `vista_productos_completa`.`nombre_usuario_modificacion` AS `nombre_usuario_modificacion`, `vista_productos_completa`.`fecha_modificacion` AS `fecha_modificacion`, `vista_productos_completa`.`id_usuario_aprobacion` AS `id_usuario_aprobacion`, `vista_productos_completa`.`nombre_usuario_aprobacion` AS `nombre_usuario_aprobacion`, `vista_productos_completa`.`fecha_aprobacion` AS `fecha_aprobacion`, `vista_productos_completa`.`activo` AS `activo` FROM `vista_productos_completa` WHERE `vista_productos_completa`.`estado_aprobacion` = 'pendiente' ;

-- --------------------------------------------------------

--
-- Estructura para la vista `vista_productos_rechazados`
--
DROP TABLE IF EXISTS `vista_productos_rechazados`;

CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `vista_productos_rechazados`  AS SELECT `vista_productos_completa`.`id_producto` AS `id_producto`, `vista_productos_completa`.`categoria` AS `categoria`, `vista_productos_completa`.`nombre_producto` AS `nombre_producto`, `vista_productos_completa`.`codigo_perfil` AS `codigo_perfil`, `vista_productos_completa`.`lado_a` AS `lado_a`, `vista_productos_completa`.`lado_b` AS `lado_b`, `vista_productos_completa`.`lado_c` AS `lado_c`, `vista_productos_completa`.`lado_d` AS `lado_d`, `vista_productos_completa`.`precio` AS `precio`, `vista_productos_completa`.`stock` AS `stock`, `vista_productos_completa`.`descripcion` AS `descripcion`, `vista_productos_completa`.`foto_producto` AS `foto_producto`, `vista_productos_completa`.`estado_aprobacion` AS `estado_aprobacion`, `vista_productos_completa`.`motivo_rechazo` AS `motivo_rechazo`, `vista_productos_completa`.`comentario_edicion` AS `comentario_edicion`, `vista_productos_completa`.`id_usuario_registro` AS `id_usuario_registro`, `vista_productos_completa`.`nombre_usuario_registro` AS `nombre_usuario_registro`, `vista_productos_completa`.`fecha_registro` AS `fecha_registro`, `vista_productos_completa`.`id_usuario_modificacion` AS `id_usuario_modificacion`, `vista_productos_completa`.`nombre_usuario_modificacion` AS `nombre_usuario_modificacion`, `vista_productos_completa`.`fecha_modificacion` AS `fecha_modificacion`, `vista_productos_completa`.`id_usuario_aprobacion` AS `id_usuario_aprobacion`, `vista_productos_completa`.`nombre_usuario_aprobacion` AS `nombre_usuario_aprobacion`, `vista_productos_completa`.`fecha_aprobacion` AS `fecha_aprobacion`, `vista_productos_completa`.`activo` AS `activo` FROM `vista_productos_completa` WHERE `vista_productos_completa`.`estado_aprobacion` = 'rechazado' ;

-- --------------------------------------------------------

--
-- Estructura para la vista `vista_reporte_completo`
--
DROP TABLE IF EXISTS `vista_reporte_completo`;

CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `vista_reporte_completo`  AS SELECT `c`.`id_compra` AS `id_compra`, `c`.`codigo_compra` AS `codigo_compra`, `c`.`fecha_compra` AS `fecha_compra`, `c`.`metodo_pago` AS `metodo_pago`, `c`.`estado_pago` AS `estado_pago`, `c`.`total` AS `total`, `dc`.`id_producto` AS `id_producto`, `p`.`nombre_producto` AS `nombre_producto`, `p`.`codigo_perfil` AS `codigo_perfil`, `p`.`categoria` AS `categoria`, `dc`.`cantidad` AS `cantidad`, `dc`.`precio_unitario` AS `precio_unitario`, `dc`.`subtotal` AS `subtotal`, CASE WHEN `c`.`tipo_usuario` = 'cliente' THEN `cl`.`nombre_completo` WHEN `c`.`tipo_usuario` = 'empleado' THEN `u`.`nombre_completo` ELSE 'Cliente General' END AS `nombre_cliente` FROM ((((`compras` `c` join `detalle_compras` `dc` on(`c`.`id_compra` = `dc`.`id_compra`)) join `productos` `p` on(`dc`.`id_producto` = `p`.`id_producto`)) left join `clientes` `cl` on(`c`.`id_usuario` = `cl`.`id_cliente` and `c`.`tipo_usuario` = 'cliente')) left join `usuarios` `u` on(`c`.`id_usuario` = `u`.`id_usuario` and `c`.`tipo_usuario` = 'empleado')) WHERE `c`.`estado_pago` = 'PAGADO' ORDER BY `c`.`fecha_compra` DESC ;

-- --------------------------------------------------------

--
-- Estructura para la vista `vista_ventas_por_categoria`
--
DROP TABLE IF EXISTS `vista_ventas_por_categoria`;

CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `vista_ventas_por_categoria`  AS SELECT `p`.`categoria` AS `categoria`, count(distinct `dc`.`id_compra`) AS `numero_ventas`, sum(`dc`.`cantidad`) AS `productos_vendidos`, sum(`dc`.`subtotal`) AS `total_ventas`, avg(`dc`.`precio_unitario`) AS `precio_promedio` FROM ((`productos` `p` join `detalle_compras` `dc` on(`p`.`id_producto` = `dc`.`id_producto`)) join `compras` `c` on(`dc`.`id_compra` = `c`.`id_compra`)) WHERE `c`.`estado_pago` = 'PAGADO' GROUP BY `p`.`categoria` ORDER BY sum(`dc`.`subtotal`) DESC ;

-- --------------------------------------------------------

--
-- Estructura para la vista `vista_ventas_por_fecha`
--
DROP TABLE IF EXISTS `vista_ventas_por_fecha`;

CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `vista_ventas_por_fecha`  AS SELECT cast(`c`.`fecha_compra` as date) AS `fecha`, count(distinct `c`.`id_compra`) AS `total_ventas`, sum(`dc`.`cantidad`) AS `total_productos_vendidos`, sum(`dc`.`subtotal`) AS `total_ingresos`, `c`.`metodo_pago` AS `metodo_pago`, `c`.`estado_pago` AS `estado_pago` FROM (`compras` `c` join `detalle_compras` `dc` on(`c`.`id_compra` = `dc`.`id_compra`)) WHERE `c`.`estado_pago` = 'PAGADO' GROUP BY cast(`c`.`fecha_compra` as date), `c`.`metodo_pago`, `c`.`estado_pago` ORDER BY cast(`c`.`fecha_compra` as date) DESC ;

-- --------------------------------------------------------

--
-- Estructura para la vista `vista_ventas_por_metodo_pago`
--
DROP TABLE IF EXISTS `vista_ventas_por_metodo_pago`;

CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `vista_ventas_por_metodo_pago`  AS SELECT `c`.`metodo_pago` AS `metodo_pago`, count(`c`.`id_compra`) AS `cantidad_transacciones`, sum(`c`.`total`) AS `total_ventas`, avg(`c`.`total`) AS `promedio_venta` FROM `compras` AS `c` WHERE `c`.`estado_pago` = 'PAGADO' GROUP BY `c`.`metodo_pago` ;

--
-- Restricciones para tablas volcadas
--

--
-- Filtros para la tabla `carrito`
--
ALTER TABLE `carrito`
  ADD CONSTRAINT `carrito_ibfk_1` FOREIGN KEY (`id_producto`) REFERENCES `productos` (`id_producto`) ON DELETE CASCADE;

--
-- Filtros para la tabla `detalle_compras`
--
ALTER TABLE `detalle_compras`
  ADD CONSTRAINT `detalle_compras_ibfk_1` FOREIGN KEY (`id_compra`) REFERENCES `compras` (`id_compra`) ON DELETE CASCADE,
  ADD CONSTRAINT `detalle_compras_ibfk_2` FOREIGN KEY (`id_producto`) REFERENCES `productos` (`id_producto`);

--
-- Filtros para la tabla `productos`
--
ALTER TABLE `productos`
  ADD CONSTRAINT `productos_ibfk_1` FOREIGN KEY (`id_usuario_registro`) REFERENCES `usuarios` (`id_usuario`) ON DELETE CASCADE,
  ADD CONSTRAINT `productos_ibfk_2` FOREIGN KEY (`id_usuario_modificacion`) REFERENCES `usuarios` (`id_usuario`) ON DELETE SET NULL,
  ADD CONSTRAINT `productos_ibfk_3` FOREIGN KEY (`id_usuario_aprobacion`) REFERENCES `usuarios` (`id_usuario`) ON DELETE SET NULL;

--
-- Filtros para la tabla `usuarios`
--
ALTER TABLE `usuarios`
  ADD CONSTRAINT `usuarios_ibfk_1` FOREIGN KEY (`id_rol`) REFERENCES `roles` (`id_rol`) ON DELETE SET NULL;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
